package com.zegreatrob.tools.digger.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.NativeArchiveSpec
import com.zegreatrob.tools.test.git.defaultAuthors
import com.zegreatrob.tools.test.git.initializeGitRepo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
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
        val contribution = Json.parseToJsonElement(output).jsonObject.getValue("data").jsonObject
        contribution["storyIds"].assertIsEqualTo(Json.encodeToJsonElement(listOf("TOOL-130")))
        contribution["authors"].assertIsEqualTo(Json.encodeToJsonElement(listOf("ada@example.org") + defaultAuthors))
        contribution["label"].assertIsEqualTo(JsonPrimitive("override"))
        contribution["semver"].assertIsEqualTo(JsonPrimitive("Minor"))
    }

    @Test
    fun allContributionsIncludeTag() = compare("all-contribution-data", ".", "--format=json", arrange = { history() }) {
        val contributions = Json.parseToJsonElement(output).jsonObject.getValue("data").jsonArray.map { it.jsonObject }
        contributions.map { it["tagName"] }.assertIsEqualTo(listOf(null, JsonPrimitive("1.0.0")))
        contributions.first()["storyIds"].assertIsEqualTo(Json.encodeToJsonElement(listOf("TOOL-130")))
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
            val baseline = workspace.runCommand(Runtime.JVM, args)
            check(baseline.status == 0) { baseline.toString() }
            file.readBytes().also { check(file.delete()) }
        }
    }) exercise {
        workspace.runCommand(Runtime.NATIVE, args)
    } verifyAnd { result ->
        result.status.assertIsEqualTo(0)
        result.errors.assertIsEqualTo("")
        file.readBytes().asList().assertIsEqualTo(expected.asList())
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
