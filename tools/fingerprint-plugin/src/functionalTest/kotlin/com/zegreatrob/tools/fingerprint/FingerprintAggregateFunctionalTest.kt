package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.security.MessageDigest

class FingerprintAggregateFunctionalTest : FingerprintFunctionalTestBase() {

    @Test
    fun `early aggregate realization keeps only selected production changes in the digest without Maven`() = setup(object {
        val app = projectDir("app")
        val lib = projectDir("lib")
        val api = writeProjectFile("lib/api/src/main/resources/value.txt", "api")
        val other = writeProjectFile("lib/other/src/main/resources/value.txt", "other")
        val digest = aggregateFingerprintFile(app)
        val args = arrayOf(":aggregateFingerprints", "--isolated-projects", "--configuration-cache")
    }) {
        writeSettings(app, "app", "lib")
        writeSettings(lib, "lib")
        lib.resolve("settings.gradle.kts").appendText("\ninclude(\"api\", \"other\")")
        writeProjectFile(
            "app/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            if (providers.gradleProperty("early").isPresent) tasks.aggregateFingerprints.get()
            tasks.aggregateFingerprints { publicationManifest.unsetConvention() }
            fingerprintConfig { includedBuilds.add("lib") }
            """,
        )
        writeProjectFile(
            "lib/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            if (providers.gradleProperty("early").isPresent) tasks.generateFingerprint.get()
            fingerprintConfig { includedProjects.add("api") }
            """,
        )
        listOf("api", "other").forEach {
            writeProjectFile("lib/$it/build.gradle.kts", """plugins { java; id("com.zegreatrob.tools.fingerprint") }""")
        }
    } exercise {
        gradle(app, *args)
        val ordinary = digest.readText()
        gradle(app, *args, "-Pearly")
        val early = digest.readText()
        other.writeText("excluded edit")
        gradle(app, *args, "-Pearly")
        val excluded = digest.readText()
        api.writeText("selected edit")
        val result = gradle(app, *args, "-Pearly")
        ProductionEdits(ordinary, early, excluded, digest.readText(), result.output)
    } verify { result ->
        result.early.assertIsEqualTo(result.ordinary)
        result.excluded.assertIsEqualTo(result.early)
        result.selected.assertIsNotEqualTo(result.excluded)
        result.output.contains("Configuration cache entry reused").assertIsEqualTo(true, result.output)
    }

    private data class ProductionEdits(val ordinary: String, val early: String, val excluded: String, val selected: String, val output: String)

    @Test
    fun `aggregation runs both producers and combines their hashes and manifests once`() = aggregate(false)

    @Test
    fun `aggregation runs both producers and combines their hashes and manifests once under isolation`() = aggregate(true)

    private fun aggregate(isolated: Boolean) = setup(object {
        val includedBuildName = "my-included-lib"
        val mainBuildName = "main-app"
        val includedDir = projectDir(includedBuildName)
        val mainDir = projectDir(mainBuildName)
    }) {
        writeSettings(includedDir, includedBuildName)
        writeSettings(mainDir, mainBuildName, includeBuildName = includedBuildName)
        writeProjectFile("$includedBuildName/build.gradle.kts", producer("included"))
        writeProjectFile(
            "$mainBuildName/build.gradle.kts",
            producer("local") + "\nfingerprintConfig { includedBuilds.add(\"$includedBuildName\") }",
        )
    } exercise {
        cachedFingerprint(isolated, mainDir, ":aggregateFingerprints", aggregateFingerprintFile(mainDir))
    } verify { result ->
        result.assertReused()
        result.fresh.task(":generateFingerprint")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        result.fresh.task(":$includedBuildName:generateFingerprint")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        val local = fingerprintFile(mainDir).readText().trim()
        val included = fingerprintFile(includedDir).readText().trim()
        included.assertIsNotEqualTo(local)
        val combined = listOf(local, included).sorted().joinToString("|")
        result.hash.assertIsEqualTo(MessageDigest.getInstance("SHA-256").digest(combined.toByteArray()).toHexString())

        val merged = aggregateFingerprintManifestFile(mainDir).readLines()
        val contributions = fingerprintManifestFile(mainDir).readLines() + fingerprintManifestFile(includedDir).readLines()
        merged.sorted().assertIsEqualTo(contributions.sorted())
        merged.filter { it.startsWith("pluginVersion|") }.sorted()
            .assertIsEqualTo(listOf("pluginVersion|included|", "pluginVersion|local|"))
        merged.filter { it.startsWith("classpath|") }.map { it.split('|')[1] }.sorted()
            .assertIsEqualTo(listOf("included-marker.txt", "local-marker.txt"))
    }

    private fun producer(name: String) = """
        plugins { id("com.zegreatrob.tools.fingerprint") }
        tasks.aggregateFingerprints { publicationManifest.unsetConvention() }
        val marker = file("$name-marker.txt").apply { writeText("$name-content") }
        tasks.named<com.zegreatrob.tools.fingerprint.FingerprintTask>("generateFingerprint") {
            pluginVersion.set("$name")
            classpath.setFrom(files(marker))
        }
    """.trimIndent()

    @Test
    fun `aggregateFingerprints skips included builds that do not have the plugin`() = setup(object {
        val includedBuildName = "naked-lib"
        val mainBuildName = "main-app"
        val nakedDir = projectDir(includedBuildName)
        val mainDir = projectDir(mainBuildName)
    }) {
        writeSettings(nakedDir, includedBuildName)
        nakedDir.resolve("build.gradle.kts").writeText("// Empty - no plugin here")

        writeSettings(mainDir, mainBuildName, includeBuildName = includedBuildName)
        mainDir.resolve("build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            """.trimIndent(),
        )
    } exercise {
        gradle(mainDir, "aggregateFingerprints", "--stacktrace", "--no-configuration-cache")
    } verify { result ->
        result.output.contains("SUCCESS")
            .assertIsEqualTo(true, "Build should succeed even with non-plugin included builds")
        val aggregateFile = mainDir.resolve("build/aggregate-fingerprint.txt")
        aggregateFile.exists().assertIsEqualTo(true, "Aggregate file should still be generated")
    }

    @Test
    fun `aggregateFingerprints works when includedBuilds is not configured`() = setup(object {
        val projectName = "aggregate-defaults-test"
        val buildScript = """
            plugins { id("com.zegreatrob.tools.fingerprint") }
        """.trimIndent()
    }) {
        writeProject(projectName, buildScript)
    } exercise {
        gradle(arguments = arrayOf("aggregateFingerprints", "--no-configuration-cache"))
    } verify { result ->
        result.task(":aggregateFingerprints")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)

        fingerprintFile().exists()
            .assertIsEqualTo(true, "Local fingerprint should be generated at ${fingerprintFile().path}")
        assertFingerprintManifestGeneratedCorrectly()

        aggregateFingerprintFile(testProjectDir).exists().assertIsEqualTo(
            true,
            "Aggregate fingerprint file should be generated at ${aggregateFingerprintFile(testProjectDir).path}",
        )
        aggregateFingerprintManifestFile(testProjectDir).exists().assertIsEqualTo(
            true,
            "Aggregate manifest log should be generated at ${aggregateFingerprintManifestFile(testProjectDir).path}",
        )
    }
}
