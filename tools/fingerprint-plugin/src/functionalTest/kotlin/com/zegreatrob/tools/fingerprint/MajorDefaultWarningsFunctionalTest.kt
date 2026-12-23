package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class MajorDefaultWarningsFunctionalTest : FingerprintFunctionalTestBase() {
    private val manifestWarning = "Fingerprint: the next major release (January 2027) will include the Maven inventory " +
        "in aggregateFingerprints when publicationManifest is omitted, which changes the aggregate digest. To adopt it, set " +
        "tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }. " +
        "To keep the production-only digest, use tasks.aggregateFingerprints { publicationManifest.unsetConvention() }."

    private val projectsWarning = "Fingerprint: the next major release (January 2027) will select every subproject " +
        "for the Maven inventory when fingerprintConfig.publicationProjects is omitted, instead of following includedProjects. " +
        "To adopt it, set fingerprintConfig { publicationProjects.set(emptySet()) }. " +
        "To keep Maven selection tied to production, set fingerprintConfig { publicationProjects.set(includedProjects) }."

    @Test
    fun `aggregation with an omitted publication manifest warns even when the configuration cache is reused`() = setup(object {
        val args = arrayOf("aggregateFingerprints", "--rerun-tasks", *configurationCacheArgs(isolated = false))
    }) {
        writeProject("sample", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
    } exercise {
        listOf(gradle(testProjectDir, *args), gradle(testProjectDir, *args))
    } verify { (stored, reused) ->
        reused.output.contains("Configuration cache entry reused").assertIsEqualTo(true, reused.output)
        listOf(stored, reused).map { it.output.occurrences(manifestWarning) }.assertIsEqualTo(listOf(1, 1))
    }

    @Test
    fun `aggregation with an explicit publication manifest choice does not warn`() = setup(object {
        val choices = listOf(
            "publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })",
            "publicationManifest.unsetConvention()",
        )
    }) exercise {
        choices.map { choice ->
            writeProject(
                "sample",
                """plugins { id("com.zegreatrob.tools.fingerprint") }
                tasks.aggregateFingerprints { $choice }""",
            )
            gradle(testProjectDir, "aggregateFingerprints", "--rerun-tasks").output.occurrences(manifestWarning)
        }
    } verify { counts ->
        counts.assertIsEqualTo(listOf(0, 0))
    }

    @Test
    fun `Maven inventory with restricted production and omitted publication projects warns`() = setup(object {
    }) {
        writeMavenProject(config = """includedProjects.set(setOf("api"))""")
    } exercise {
        gradle(testProjectDir, "generatePublicationFingerprints", *configurationCacheArgs(isolated = false))
    } verify { result ->
        result.output.occurrences(projectsWarning).assertIsEqualTo(1, result.output)
    }

    @Test
    fun `Maven inventory does not warn when its selection will not change`() = setup(object {
        val configs = listOf(
            """includedProjects.set(setOf("api")); publicationProjects.set(emptySet())""",
            """includedProjects.set(setOf("api")); publicationProjects.set(includedProjects)""",
            "",
        )
    }) exercise {
        configs.map { config ->
            writeMavenProject(config)
            gradle(testProjectDir, "generatePublicationFingerprints", "--rerun-tasks").output.occurrences(projectsWarning)
        }
    } verify { counts ->
        counts.assertIsEqualTo(listOf(0, 0, 0))
    }

    private fun writeMavenProject(config: String) {
        writeProject(
            "sample",
            """plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { $config }""",
        )
        settingsFile.appendText("\ninclude(\"api\", \"bom\")")
        projectDir("api")
        projectDir("bom")
    }

    private fun String.occurrences(text: String) = split(text).size - 1
}
