package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class MajorDefaultWarningsFunctionalTest : FingerprintFunctionalTestBase() {
    // Wording can change. These name the omitted setting and the choices that settle it, which callers copy from the warning.
    private val manifestWarning = "The publicationManifest default was used"
    private val manifestChoices = listOf(
        "publicationManifest.unsetConvention()",
        "publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })",
    )
    private val projectsWarning = "The publicationProjects default was used"
    private val projectsChoices = listOf("publicationProjects.set(includedProjects)", "publicationProjects.set(emptySet())")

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
        manifestChoices.filterNot { it in stored.output }.assertIsEqualTo(emptyList(), stored.output)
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
    fun `aggregation warns when the default manifest is finalized or read before clearing it`() = setup(object {
        val frozen = "publicationManifest.finalizeValue()"
        val clearedAfterRead = "publicationManifest.isPresent; publicationManifest.unsetConvention()"
    }) exercise {
        (listOf(frozen, clearedAfterRead) + manifestChoices).map { choice ->
            writeProject(
                "sample",
                """plugins { id("com.zegreatrob.tools.fingerprint") }
                tasks.aggregateFingerprints { $choice }""",
            )
            gradle(testProjectDir, "aggregateFingerprints", "--rerun-tasks").output.occurrences(manifestWarning)
        }
    } verify { counts ->
        counts.assertIsEqualTo(listOf(1, 1, 0, 0))
    }

    @Test
    fun `Maven inventory with restricted production and omitted publication projects warns`() = setup(object {
    }) {
        writeMavenProject(config = """includedProjects.set(setOf("api"))""")
    } exercise {
        gradle(testProjectDir, "generatePublicationFingerprints", *configurationCacheArgs(isolated = false))
    } verify { result ->
        result.output.occurrences(projectsWarning).assertIsEqualTo(1, result.output)
        projectsChoices.filterNot { it in result.output }.assertIsEqualTo(emptyList(), result.output)
    }

    @Test
    fun `restricted production warns when inherited projects are finalized or read before an override`() = setup(object {
        val restricted = """includedProjects.set(setOf("api"))"""
        val frozen = "$restricted; publicationProjects.finalizeValue()"
        val overridden = "$restricted; publicationProjects.get(); publicationProjects.set(emptySet()); includedProjects.set(emptySet())"
        val frozenAll = "publicationProjects.finalizeValue(); $restricted"
        val configs = listOf(frozen, overridden) + projectsChoices.map { "$restricted; $it" } + listOf("", frozenAll)
    }) exercise {
        configs.map { config ->
            writeMavenProject(config)
            gradle(testProjectDir, "generatePublicationFingerprints", "--rerun-tasks").output.occurrences(projectsWarning)
        }
    } verify { counts ->
        counts.assertIsEqualTo(listOf(1, 1, 0, 0, 0, 0))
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
