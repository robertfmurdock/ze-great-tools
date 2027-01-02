package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class ReleaseDecisionWorkflowTest {
    @TempDir lateinit var directory: File

    @Test
    fun onlyAnExplicitDecisionFromASuccessfulComparisonReachesVersionSelection() = setup(object {
        val workflow = File("../.github/workflows/main.yml").readText()
        val script = workflow.substringAfter("      - name: Compare release and calculate version\n        run: |\n", "")
            .substringBefore("\n      - ").trimIndent()
    }) {
        executable("git", "echo 0123456789012345678901234567890123456789")
        executable(
            "gradlew",
            """
            case "$*" in
              previousVersion*) echo 6.1.1; exit "${'$'}RESOLUTION" ;;
              *:compareRelease*)
                case "$*" in
                  *-PfingerprintReleaseDecision=true*--github*) printf '%s\n' "${'$'}EXPORT" >> "${'$'}GITHUB_OUTPUT" ;;
                esac
                exit "${'$'}COMPARISON" ;;
              calculateVersion*) echo "$*" > version ;;
              *) exit 2 ;;
            esac
            """,
        )
    } exercise {
        listOf(
            runStep(script, "decision=unchanged"),
            runStep(script, "decision=changed"),
            runStep(script, "decision=changed", resolution = 1),
            runStep(script, "decision=unchanged", comparison = 1),
            runStep(script, ""),
            runStep(script, "decision=unavailable"),
            runStep(script, "decision=unchanged\ndecision=changed"),
        )
    } verify { outcomes ->
        val stopped = false to null
        assertEquals(
            listOf(
                true to "calculateVersion -PexportToGithub=true -PtaggerForceSnapshot=true --scan",
                true to "calculateVersion -PexportToGithub=true -PtaggerForceSnapshot=false --scan",
                stopped,
                stopped,
                stopped,
                stopped,
                stopped,
            ),
            outcomes,
        )
    }

    private fun executable(name: String, script: String) = directory.resolve(name).apply {
        writeText("#!/bin/sh\n" + script.trimIndent())
        setExecutable(true)
    }

    private fun runStep(script: String, export: String, resolution: Int = 0, comparison: Int = 0): Pair<Boolean, String?> {
        val work = java.nio.file.Files.createTempDirectory(directory.toPath(), "runner").toFile()
        directory.resolve("gradlew").copyTo(work.resolve("gradlew")).setExecutable(true)
        val stale = work.resolve("old").apply { writeText("decision=changed\n") }
        val process = ProcessBuilder("bash", "-e", "-c", script).directory(work)
        process.environment().apply {
            put("PATH", "$directory:${get("PATH")}")
            put("RUNNER_TEMP", work.path)
            put("GITHUB_ENV", work.resolve("env").path)
            put("GITHUB_OUTPUT", stale.path)
            put("FINGERPRINT_MATCHES_PREVIOUS", "true")
            put("EXPORT", export)
            put("COMPARISON", comparison.toString())
            put("RESOLUTION", resolution.toString())
        }
        return (process.start().waitFor() == 0) to work.resolve("version").takeIf(File::isFile)?.readText()?.trim()
    }
}
