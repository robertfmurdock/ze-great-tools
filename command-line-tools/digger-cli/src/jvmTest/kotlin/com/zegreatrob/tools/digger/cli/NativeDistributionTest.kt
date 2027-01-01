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
import kotlin.test.Test

class NativeDistributionTest : NativeArchiveSpec("digger") {
    @Test
    fun currentContributionUsesConfiguredPatternsAndLabelOverride() = setup(workspace) {
        commitFeatureWithCoAuthorAfterRelease()
    } exercise {
        runJvmAndNative("current-contribution-data", ".", "--format=json", "--label=override")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        val contribution = runs.native.data.jsonObject
        contribution["storyIds"].assertIsEqualTo(Json.encodeToJsonElement(listOf("TOOL-130")))
        contribution["authors"].assertIsEqualTo(Json.encodeToJsonElement(listOf("ada@example.org") + defaultAuthors))
        contribution["label"].assertIsEqualTo(JsonPrimitive("override"))
        contribution["semver"].assertIsEqualTo(JsonPrimitive("Minor"))
    }

    @Test
    fun allContributionsKeepTheNewStorySeparateFromTheTaggedRelease() = setup(workspace) {
        commitFeatureWithCoAuthorAfterRelease()
    } exercise {
        runJvmAndNative("all-contribution-data", ".", "--format=json")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        val contributions = runs.native.data.jsonArray.map { it.jsonObject }
        contributions.map { it["tagName"] }.assertIsEqualTo(listOf(null, JsonPrimitive("1.0.0")))
        contributions.first()["storyIds"].assertIsEqualTo(Json.encodeToJsonElement(listOf("TOOL-130")))
        contributions.last()["storyIds"]?.jsonArray.orEmpty().assertIsEqualTo(emptyList())
    }

    @Test
    fun relocatedGuideShowsWhenToUseDigger() = setup(workspace) exercise {
        runJvmAndNative("guide")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("Use Digger when").assertIsEqualTo(true)
    }

    @Test
    fun relocatedHelpListsCurrentContributionData() = setup(workspace) exercise {
        runJvmAndNative("--help")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("current-contribution-data").assertIsEqualTo(true)
    }

    @Test
    fun outsideARepositoryTheDefaultExplainsHowToInspectLocalTags() = setup(workspace) exercise {
        runJvmAndNative("current-contribution-data", ".")
    } verify { runs ->
        runs.assertSameFailureStatusAndStdout()
        runs.native.errors.contains("Cannot inspect local release tags").assertIsEqualTo(true, runs.native.errors)
        runs.native.errors.assertIsEqualTo(runs.jvm.errors)
    }

    @Test
    fun outsideARepositoryLocalModeNamesTheFailedGitCommand() = setup(workspace) exercise {
        runJvmAndNative("current-contribution-data", ".", "--no-require-fresh-tags")
    } verify { runs ->
        runs.assertSameFailureStatusAndStdout()
        runs.native.errors.contains("Command failed: git").assertIsEqualTo(true, runs.native.errors)
    }

    @Test
    fun contributionFileMatchesJvmBytesAtAUnicodePath() = setup(object {
        init {
            workspace.commitFeatureWithCoAuthorAfterRelease()
        }

        val file = workspace.resolve("output é.json")
        val args = arrayOf("current-contribution-data", ".", "--output-file=${file.name}")
        val expected = file.captureJvmFileAndRestoreOriginal(args)
    }) exercise {
        workspace.runCommand(Runtime.NATIVE, args)
    } verify { result ->
        result.status.assertIsEqualTo(0)
        result.errors.assertIsEqualTo("")
        file.readBytes().asList().assertIsEqualTo(expected.asList())
    }

    // Inspect the wire fields directly. ContributionParser falls back to storyId when storyIds is missing.
    private val Result.data get() = Json.parseToJsonElement(output).jsonObject.getValue("data")

    private fun File.commitFeatureWithCoAuthorAfterRelease() {
        resolve(".digger").writeText("""{"storyIdRegex":"(?<storyId>TOOL-[0-9]+)","versionRegex":"(?<major>BREAK)|(?<minor>FEATURE)|(?<patch>FIX)|(?<none>SKIP)","label":"setting","requireFreshTags":false}""")
        initializeGitRepo(
            absolutePath,
            addFileNames = setOf(".digger"),
            commits = listOf("initial", "FEATURE café TOOL-130\n\nCo-authored-by: Ada <ada@example.org>"),
            initialTag = "1.0.0",
        )
    }
}
