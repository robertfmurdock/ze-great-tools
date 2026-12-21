package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.util.jar.JarOutputStream

class FingerprintArchiveNameFunctionalTest : FingerprintFunctionalTestBase() {

    @Test
    fun `renamed published artifact invalidates up-to-date outputs`() = renameWithoutCache("publishedArtifacts")

    @Test
    fun `renamed compile classpath entry invalidates up-to-date outputs`() = renameWithoutCache("classpath")

    @Test
    fun `renamed published artifact has a distinct relocatable cache entry`() = renameWithCache("publishedArtifacts")

    @Test
    fun `renamed compile classpath entry has a distinct relocatable cache entry`() = renameWithCache("classpath")

    @Test
    fun `renaming a named classpath jar invalidates incremental and cached fingerprints`() = namedArchiveChange("after.jar", ::renameArchive)

    @Test
    fun `a comment-only change invalidates named classpath fingerprints`() = namedArchiveChange("before.jar") { dir ->
        writeArchive(dir, comment = "changed")
    }

    private fun namedArchiveChange(name: String, change: (File) -> Unit) = setup(object {
        val original = projectDir("original")
        val relocated = projectDir("relocated")
        val input = """namedClasspath("desktop", archive)"""
    }) {
        writeFixture(original, input)
        writeFixture(relocated, input)
    } exercise {
        val baseline = fingerprint(original, "before.jar", "--build-cache")
        change(original)
        val incremental = fingerprint(original, name, "--build-cache")
        change(relocated)
        val restored = fingerprint(relocated, name, "--build-cache")
        val fresh = fingerprint(relocated, name, "--no-build-cache", "--rerun-tasks")
        listOf(baseline, incremental, restored, fresh)
    } verify { (baseline, incremental, restored, fresh) ->
        assertFingerprintChanged(baseline.outputs.hash, fresh.outputs.hash, "Named archive identity changed")
        incremental.assertIsEqualTo(fresh.copy(outcome = TaskOutcome.SUCCESS))
        restored.assertIsEqualTo(fresh.copy(outcome = TaskOutcome.FROM_CACHE))
    }

    private fun renameWithoutCache(input: String) = setup(object {
        val checkout = projectDir("checkout")
    }) {
        writeFixture(checkout, "$input.setFrom(archive)")
    } exercise {
        val baseline = fingerprint(checkout, "before.jar", "--no-build-cache")
        val unchanged = fingerprint(checkout, "before.jar", "--no-build-cache")
        renameArchive(checkout)
        val renamed = fingerprint(checkout, "after.jar", "--no-build-cache")
        val fresh = fingerprint(checkout, "after.jar", "--no-build-cache", "--rerun-tasks")
        listOf(baseline, unchanged, renamed, fresh)
    } verify { (baseline, unchanged, renamed, fresh) ->
        unchanged.assertIsEqualTo(baseline.copy(outcome = TaskOutcome.UP_TO_DATE))
        renamed.assertIsEqualTo(fresh.copy(outcome = TaskOutcome.SUCCESS))
        assertFingerprintChanged(baseline.outputs.hash, fresh.outputs.hash, "Archive name is part of the digest")
    }

    private fun renameWithCache(input: String) = setup(object {
        val original = projectDir("original")
        val relocated = projectDir("relocated")
    }) {
        writeFixture(original, "$input.setFrom(archive)")
        writeFixture(relocated, "$input.setFrom(archive)")
    } exercise {
        val baseline = fingerprint(original, "before.jar", "--build-cache")
        val restored = fingerprint(relocated, "before.jar", "--build-cache")
        relocated.resolve("build").deleteRecursively()
        renameArchive(relocated)
        val renamed = fingerprint(relocated, "after.jar", "--build-cache")
        val fresh = fingerprint(relocated, "after.jar", "--no-build-cache", "--rerun-tasks")
        original.resolve("build").deleteRecursively()
        renameArchive(original)
        val renamedRestored = fingerprint(original, "after.jar", "--build-cache")
        listOf(baseline, restored, renamed, fresh, renamedRestored)
    } verify { (baseline, restored, renamed, fresh, renamedRestored) ->
        restored.assertIsEqualTo(baseline.copy(outcome = TaskOutcome.FROM_CACHE))
        renamed.assertIsEqualTo(fresh.copy(outcome = TaskOutcome.SUCCESS))
        renamedRestored.assertIsEqualTo(fresh.copy(outcome = TaskOutcome.FROM_CACHE))
    }

    private fun writeFixture(dir: File, input: String) {
        writeSettings(dir, "archive-name")
        dir.resolve("settings.gradle.kts").appendText(
            "\nbuildCache { local { directory = file(\"../cache\") } }\n",
        )
        dir.resolve("build.gradle.kts").writeText(
            """
            import com.zegreatrob.tools.fingerprint.FingerprintTask

            plugins { id("com.zegreatrob.tools.fingerprint") }

            tasks.named<FingerprintTask>("generateFingerprint") {
                pluginVersion.set("fixed-version")
                val archive = files(providers.gradleProperty("archiveName"))
                $input
            }
            """.trimIndent(),
        )
        writeArchive(dir, comment = "initial")
    }

    private fun writeArchive(dir: File, comment: String) {
        JarOutputStream(dir.resolve("before.jar").outputStream()).use { it.setComment(comment) }
    }

    private fun renameArchive(dir: File) {
        Files.move(dir.resolve("before.jar").toPath(), dir.resolve("after.jar").toPath())
    }

    private fun fingerprint(dir: File, name: String, vararg args: String): Execution {
        val result = gradle(dir, "generateFingerprint", "-ParchiveName=$name", *args)
        return Execution(
            result.task(":generateFingerprint")?.outcome,
            FingerprintRun(fingerprintFile(dir).readText(), fingerprintManifestFile(dir).readText()),
        )
    }

    private data class Execution(val outcome: TaskOutcome?, val outputs: FingerprintRun)
}
