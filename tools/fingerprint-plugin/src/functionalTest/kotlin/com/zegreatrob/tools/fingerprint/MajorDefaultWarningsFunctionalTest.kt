package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class MajorDefaultWarningsFunctionalTest : FingerprintFunctionalTestBase() {
    private val manifestWarning = "aggregateFingerprints omits publicationManifest, so its digest covers production files only. " +
        "The next major release will include the Maven inventory by default, which changes the aggregate digest. " +
        "To keep today's behavior, set tasks.aggregateFingerprints { publicationManifest.unsetConvention() }. " +
        "To adopt the new default now, set " +
        "tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }."

    private val projectsWarning = "fingerprintConfig omits publicationProjects, so the Maven inventory follows includedProjects. " +
        "The next major release will select every subproject by default. " +
        "To keep today's behavior, set fingerprintConfig { publicationProjects.set(includedProjects) }. " +
        "To adopt the new default now, set fingerprintConfig { publicationProjects.set(emptySet()) }."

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
    fun `omitting the manifest after an explicit production-only run warns instead of reusing the cached result`() = setup(object {
        val args = arrayOf("aggregateFingerprints", "--build-cache")
    }) {
        writeProject(
            "sample",
            """plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.aggregateFingerprints { publicationManifest.unsetConvention() }""",
        )
        isolateBuildCache()
        gradle(testProjectDir, *args)
        testProjectDir.resolve("build").deleteRecursively()
        writeBuild("""plugins { id("com.zegreatrob.tools.fingerprint") }""")
    } exercise {
        gradle(testProjectDir, *args)
    } verify { result ->
        result.output.occurrences(manifestWarning).assertIsEqualTo(1, result.output)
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

    // A cache shared across test runs could already hold the omitted configuration's result.
    private fun isolateBuildCache() = testProjectDir.resolve("settings.gradle.kts")
        .appendText("\nbuildCache { local { directory = file(\"isolated-build-cache\") } }\n")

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
