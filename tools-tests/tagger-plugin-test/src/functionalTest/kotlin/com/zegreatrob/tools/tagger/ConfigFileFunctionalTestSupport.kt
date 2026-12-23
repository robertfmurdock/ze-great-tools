package com.zegreatrob.tools.tagger

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.UnexpectedBuildFailure
import java.io.File
import java.io.StringWriter

internal object ConfigFileFunctionalTestSupport {
    private fun file(projectDir: String, name: String) = File(projectDir, name)

    fun addFileNames(): Set<String> = setOf("build.gradle.kts", "settings.gradle", ".gitignore", ".tagger")

    fun setupConfigFileBuild(projectDir: String) {
        file(projectDir, "settings.gradle").writeText("")
        file(projectDir, ".gitignore").writeText(".gradle")
        file(projectDir, "build.gradle.kts").writeText(
            """
            plugins {
                id("com.zegreatrob.tools.tagger")
            }
            """.trimIndent(),
        )
    }

    fun writeTaggerFile(projectDir: String, entries: List<String>) {
        file(projectDir, ".tagger").writeText(
            """
            {
              ${entries.joinToString(",\n  ")}
            }
            """.trimIndent(),
        )
    }

    fun writeRawTaggerFile(projectDir: String, contents: String) {
        file(projectDir, ".tagger").writeText(contents)
    }

    fun gradleOutput(projectDir: String, vararg arguments: String): Result<String> = runCatching {
        GradleRunner.create()
            .withPluginClasspath()
            .forwardOutput()
            .withArguments(*arguments)
            .withProjectDir(File(projectDir))
            .build().output
    }

    fun calculateVersion(projectDir: String, enableTransparency: Boolean = false): TestResult {
        // Quiet runs hide Git commands whatever the setting, so they cannot show that it works.
        val logLevel = if (enableTransparency) emptyList() else listOf("-q")
        val streams = try {
            GradleRunner.create()
                .withPluginClasspath()
                .withArguments(listOf("calculateVersion") + logLevel)
                .withProjectDir(File(projectDir))
                .buildCapturingStreams()
        } catch (failure: UnexpectedBuildFailure) {
            return TestResult.Failure(failure.message.orEmpty())
        }
        val (warnings, details) = streams.stderr.lines().filter { it.isNotBlank() }.partition { it.startsWith("⚠️") }
        val commands = streams.stdout.lines().filter { it.startsWith("git ") }
        return TestResult.Success(streams.stdout.trim(), (commands + details).joinToString("\n"), warnings)
    }

    fun quoted(name: String, value: String?) = value?.let { "\"$name\": \"$it\"" }

    fun bool(name: String, value: Boolean?) = value?.let { "\"$name\": $it" }

    fun escaped(name: String, value: String?) = value?.replace("\\", "\\\\")?.let { "\"$name\": \"$it\"" }
}

/** What a caller can redirect separately. TestKit's own output merges the streams. */
internal data class Streams(val stdout: String, val stderr: String)

internal fun GradleRunner.buildCapturingStreams(): Streams {
    val stdout = StringWriter()
    val stderr = StringWriter()
    forwardStdOutput(stdout).forwardStdError(stderr).build()
    return Streams("$stdout", "$stderr")
}
