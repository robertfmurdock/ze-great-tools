package com.zegreatrob.tools.digger.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.NativeArchiveSpec
import com.zegreatrob.tools.test.git.initializeGitRepo
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test

class NativeDistributionTest : NativeArchiveSpec("digger") {
    @Test
    fun taggedContributionIncludesCustomStoryAndCoAuthor() = compare(
        "current-contribution-data",
        ".",
        "--format=json",
        "--label=override",
        arrange = { history() },
    ) {
        output.contains("TOOL-130").assertIsEqualTo(true)
        output.contains("ada@example.org").assertIsEqualTo(true)
        output.contains("override").assertIsEqualTo(true)
        output.contains("Minor").assertIsEqualTo(true)
    }

    @Test
    fun allContributionsIncludeTag() = compare("all-contribution-data", ".", "--format=json", arrange = { history() }) {
        output.contains("1.0.0").assertIsEqualTo(true)
        output.contains("TOOL-130").assertIsEqualTo(true)
    }

    @Test
    fun relocatedGuide() = compare("guide") { output.isNotBlank().assertIsEqualTo(true) }

    @Test
    fun relocatedHelp() = compare("--help") { output.contains("current-contribution-data").assertIsEqualTo(true) }

    @Test
    fun gitFailureNamesFailedCommand() = compare("current-contribution-data", ".", status = 1, matchErrors = false) {
        errors.contains("Command failed: git").assertIsEqualTo(true)
    }

    @Test
    fun outputFileMatchesJvm() = setup(object {
        val workspace = createTempDirectory("digger é ").toFile().canonicalFile.apply { history() }
        val file = workspace.resolve("output é.json")
        val args = arrayOf("current-contribution-data", ".", "--output-file=${file.name}")
        val expected = run {
            workspace.runCommand(jvmCommand, args)
            file.readText().also { check(file.delete()) }
        }
    }) exercise {
        workspace.runCommand(nativeCommand, args, native = true)
    } verifyAnd { result ->
        result.status.assertIsEqualTo(0)
        result.errors.assertIsEqualTo("")
        file.readText().assertIsEqualTo(expected)
    } teardown {
        workspace.deleteRecursively()
    }

    private fun File.history() {
        resolve(".digger").writeText("""{"storyIdRegex":"(?<storyId>TOOL-[0-9]+)","versionRegex":"(?<major>BREAK)|(?<minor>FEATURE)|(?<patch>FIX)|(?<none>SKIP)","label":"setting"}""")
        initializeGitRepo(
            absolutePath,
            addFileNames = setOf(".digger"),
            commits = listOf("initial", "FEATURE café TOOL-130\n\nCo-authored-by: Ada <ada@example.org>"),
            initialTag = "1.0.0",
        )
    }
}
