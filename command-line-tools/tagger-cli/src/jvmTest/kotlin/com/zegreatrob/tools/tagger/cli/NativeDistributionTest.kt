package com.zegreatrob.tools.tagger.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.NativeArchiveSpec
import com.zegreatrob.tools.test.git.initializeGitRepo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.io.path.createTempDirectory
import kotlin.test.Test

class NativeDistributionTest : NativeArchiveSpec("tagger") {
    @Test
    fun relocatedHelp() = compare("--help") { output.contains("calculate-version").assertIsEqualTo(true) }

    @Test
    fun relocatedGuide() = compare("guide") { output.isNotBlank().assertIsEqualTo(true) }

    @Test
    fun annotatedHistoryWithLargeBodyAndLiteralTrace() = compare(
        "--show-commands",
        "calculate-version",
        "--format=json",
        "--release-branch=master",
        arrange = {
            resolve(".tagger").writeText("""{"releaseBranch":"other"}""")
            initializeGitRepo(
                absolutePath,
                addFileNames = setOf(".tagger"),
                commits = listOf("initial", "[minor] café\n\n" + "é".repeat(40000)),
                initialTag = "1.0.0",
            )
        },
    ) {
        output.contains("\"1.1.0\"").assertIsEqualTo(true)
        errors.contains("%n").assertIsEqualTo(true)
    }

    @Test
    fun invalidSettings() = compare(
        "calculate-version",
        status = 1,
        arrange = { resolve(".tagger").writeText("{") },
    ) { errors.isNotBlank().assertIsEqualTo(true) }

    @Test
    fun missingDirectory() = compare("calculate-version", "missing", status = 1, matchErrors = false) {
        errors.contains("Cannot launch process in missing").assertIsEqualTo(true)
    }

    @Test
    fun mergesSettingsLikeJvm() = setup(object {
        val workspace = createTempDirectory("settings é ").toFile().canonicalFile
        val file = workspace.resolve(".tagger")
        val initial = """{"releaseBranch":"café"}"""
        val args = arrayOf("generate-settings-file", "--file", "--merge=true")
        val expected = run {
            file.writeText(initial)
            val baseline = workspace.runCommand(Runtime.JVM, args)
            check(baseline.status == 0) { baseline.toString() }
            file.readText().also { file.writeText(initial) }
        }
    }) exercise {
        workspace.runCommand(Runtime.NATIVE, args)
    } verifyAnd { result ->
        result.status.assertIsEqualTo(0)
        val actual = file.readText()
        actual.assertIsEqualTo(expected)
        val settings = Json.parseToJsonElement(actual).jsonObject
        settings["releaseBranch"].assertIsEqualTo(JsonPrimitive("café"))
        settings["implicitPatch"].assertIsEqualTo(JsonPrimitive(true))
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun pushesAnnotatedTagToLocalOrigin() = setup(object {
        val root = createTempDirectory("local origin é ").toFile().canonicalFile
        val origin = root.resolve("origin").apply { mkdir() }
        val workspace = root.resolve("work").apply { mkdir() }
        val head = run {
            runProcess(listOf("git", "init", "--bare"), origin.path)
            initializeGitRepo(workspace.path, origin.path, emptySet(), listOf("initial")).headCommitId()
        }
    }) exercise {
        workspace.runCommand(
            Runtime.NATIVE,
            arrayOf("tag", "--version=1.0.0", "--release-branch=master", "--user-name=Test", "--user-email=test@example.org"),
        )
    } verifyAnd { result ->
        result.status.assertIsEqualTo(0, result.toString())
        runProcess(listOf("git", "cat-file", "-t", "1.0.0"), origin.path).trim().assertIsEqualTo("tag")
        runProcess(listOf("git", "rev-parse", "1.0.0^{}"), origin.path).trim().assertIsEqualTo(head)
    } teardown {
        root.deleteRecursively()
    }
}
