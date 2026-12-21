package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.io.File

class FingerprintSourcePathFunctionalTest : FingerprintFunctionalTestBase() {

    @Test
    fun movingUnchangedSourceBetweenTreesInvalidatesFingerprintButRelocatingCheckoutReusesIt() = setup(object {
        val first = consumer("one")
        val relocated = consumer("two")
    }) {
        first.resolve("a/config.txt").writeText("x")
        relocated.resolve("b/config.txt").writeText("x")
    } exercise {
        val seed = fingerprint(first, "--build-cache")
        java.nio.file.Files.move(first.toPath().resolve("a/config.txt"), first.toPath().resolve("b/config.txt"))
        object {
            val original = seed.outputs
            val incremental = fingerprint(first, "--build-cache")
            val clean = fingerprint(first, "clean", "--build-cache")
            val restored = fingerprint(relocated, "--build-cache")
            val forced = fingerprint(first, "--rerun-tasks", "--no-build-cache").outputs
        }
    } verify { result ->
        result.forced.hash.assertIsNotEqualTo(result.original.hash)
        result.forced.manifest.contains("source|b/config.txt|").assertIsEqualTo(true)
        result.forced.projects.contains("b/config.txt").assertIsEqualTo(true)
        result.incremental.outputs.assertIsEqualTo(result.forced)
        result.clean.assertIsEqualTo(Run(TaskOutcome.FROM_CACHE, result.forced))
        result.restored.assertIsEqualTo(Run(TaskOutcome.FROM_CACHE, result.forced))
    }

    private fun consumer(name: String) = projectDir(name).apply {
        resolve("a").mkdir()
        resolve("b").mkdir()
        writeSettings(this, "probe")
        resolve("settings.gradle.kts").appendText("\nbuildCache { local { directory = file(\"../cache\") } }")
        resolve("build.gradle.kts").writeText(
            """
            import com.zegreatrob.tools.fingerprint.FingerprintTask
            plugins {
                base
                id("com.zegreatrob.tools.fingerprint") apply false
            }
            tasks.register<FingerprintTask>("plain") {
                baseDir.set(layout.projectDirectory)
                buildName.set("probe")
                pluginVersion.set("9.9.6")
                sources.from(fileTree("a"), fileTree("b"))
                outputFile.set(layout.buildDirectory.file("hash"))
                manifestFile.set(layout.buildDirectory.file("manifest"))
                projectManifest.set(layout.buildDirectory.file("projects"))
            }
            """.trimIndent(),
        )
    }

    private fun fingerprint(dir: File, vararg args: String): Run {
        val build = gradle(dir, *args, "plain", "--configuration-cache")
        fun output(name: String) = dir.resolve("build/$name").readText()
        return Run(build.task(":plain")?.outcome, Outputs(output("hash"), output("manifest"), output("projects")))
    }

    private data class Run(val outcome: TaskOutcome?, val outputs: Outputs)
    private data class Outputs(val hash: String, val manifest: String, val projects: String)
}
