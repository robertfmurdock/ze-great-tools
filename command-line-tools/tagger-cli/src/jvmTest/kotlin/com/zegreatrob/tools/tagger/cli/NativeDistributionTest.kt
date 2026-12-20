package com.zegreatrob.tools.tagger.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.NativeArchiveSpec
import com.zegreatrob.tools.test.git.initializeGitRepo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test

class NativeDistributionTest : NativeArchiveSpec("tagger") {
    @Test
    fun relocatedHelpListsCalculateVersion() = setup(workspace) exercise {
        runJvmAndNative("--help")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("calculate-version").assertIsEqualTo(true)
    }

    @Test
    fun relocatedGuideShowsWhenToUseTagger() = setup(workspace) exercise {
        runJvmAndNative("guide")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("Use Tagger when").assertIsEqualTo(true)
    }

    @Test
    fun calculationFindsAnEarlierMinorChangeBeyondALargeGitMessage() = setup(workspace) {
        // Git prints newest first. Truncating the log before the older feature would yield 1.0.1.
        val largePatch = "[patch] café\n\n" + "é".repeat(40000)
        initializeGitRepo(
            absolutePath,
            addFileNames = emptySet(),
            commits = listOf("initial", "[minor] earlier feature", largePatch),
            initialTag = "1.0.0",
        )
    } exercise {
        runJvmAndNative("calculate-version", "--format=json", "--release-branch=master")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.version.assertIsEqualTo("1.1.0")
    }

    @Test
    fun commandTraceKeepsLiteralGitFormatOnStderrAndVersionJsonOnStdout() = setup(workspace) {
        resolve(".tagger").writeText("""{"releaseBranch":"other"}""")
        initializeGitRepo(
            absolutePath,
            addFileNames = setOf(".tagger"),
            commits = listOf("initial", "[minor] café"),
            initialTag = "1.0.0",
        )
    } exercise {
        runJvmAndNative("--show-commands", "calculate-version", "--format=json", "--release-branch=master")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        // Git uses %n in its format string. Treating the trace as a printf format corrupted stderr.
        runs.native.errors.contains("%n").assertIsEqualTo(true)
        runs.native.version.assertIsEqualTo("1.1.0")
    }

    private val Result.version get() = Json.decodeFromString<VersionSuccessResponse>(output).data.version

    @Test
    fun malformedSettingsFailWithTheJvmDiagnostic() = setup(workspace) {
        resolve(".tagger").writeText("{")
    } exercise {
        runJvmAndNative("calculate-version")
    } verify { runs ->
        runs.assertSameFailureStatusAndStdout()
        runs.native.errors.assertIsEqualTo(runs.jvm.errors)
        runs.native.errors.isNotBlank().assertIsEqualTo(true)
    }

    @Test
    fun launchFailureIdentifiesTheMissingDirectory() = setup(workspace) exercise {
        runJvmAndNative("calculate-version", "missing")
    } verify { runs ->
        runs.assertSameFailureStatusAndStdout()
        runs.native.errors.contains("Cannot launch process in missing").assertIsEqualTo(true)
    }

    @Test
    fun mergingDefaultsPreservesTheConfiguredReleaseBranch() = setup(object {
        val file = workspace.resolve(".tagger").apply { writeText("""{"releaseBranch":"café"}""") }
        val args = arrayOf("generate-settings-file", "--file", "--merge=true")
        val expected = file.captureJvmFileAndRestoreOriginal(args)
    }) exercise {
        workspace.runCommand(Runtime.NATIVE, args)
    } verify { result ->
        result.status.assertIsEqualTo(0)
        val actual = file.readBytes()
        actual.asList().assertIsEqualTo(expected.asList())
        val settings = Json.parseToJsonElement(actual.decodeToString()).jsonObject
        settings["releaseBranch"].assertIsEqualTo(JsonPrimitive("café"))
        settings["implicitPatch"].assertIsEqualTo(JsonPrimitive(true))
    }

    @Test
    fun nativeTagVerifiesJvmCalculationBeforePushingAnnotatedTagToLocalOrigin() = setup(object {
        val origin = workspace.resolve("origin").apply { mkdir() }
        val repository = workspace.resolve("work").apply { mkdir() }
        val head = run {
            runProcess(listOf("git", "init", "--bare"), origin.path)
            initializeGitRepo(repository.path, origin.path, emptySet(), listOf("initial", "[patch] change"), "0.9.9").headCommitId()
        }
    }) exercise {
        val calculated = repository.runCommand(
            Runtime.JVM,
            arrayOf("calculate-version", "--provenance=required", "--release-branch=master"),
        )
        calculated to repository.runCommand(
            Runtime.NATIVE,
            arrayOf("tag", "--version=${calculated.output.trim()}", "--provenance=required", "--release-branch=master", "--user-name=Test", "--user-email=test@example.org"),
        )
    } verify { (calculated, result) ->
        calculated.output.trim().assertIsEqualTo("0.9.10", calculated.errors)
        result.status.assertIsEqualTo(0, result.toString())
        runProcess(listOf("git", "cat-file", "-t", "0.9.10"), origin.path).trim().assertIsEqualTo("tag")
        runProcess(listOf("git", "rev-parse", "0.9.10^{}"), origin.path).trim().assertIsEqualTo(head)
    }
}
