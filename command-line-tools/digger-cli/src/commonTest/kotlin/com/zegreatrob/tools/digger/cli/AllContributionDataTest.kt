package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.AllContributionTestSpec
import com.zegreatrob.tools.test.git.defaultAuthors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertNotNull

class AllContributionDataTest : AllContributionTestSpec {

    override lateinit var projectDir: String

    override val addFileNames: Set<String> = emptySet()
    private lateinit var arguments: List<String>
    private val outputFile: String get() = "$projectDir/temp-file.json"

    override fun setupWithDefaults() {
        arguments = listOf(
            "all-contribution-data",
            "--output-file=$outputFile",
            projectDir,
        )
    }

    override fun setupWithOverrides(
        label: String?,
        majorRegex: String?,
        minorRegex: String?,
        patchRegex: String?,
        noneRegex: String?,
        storyRegex: String?,
        easeRegex: String?,
        tagRegex: String?,
        versionRegex: String?,
        annotatedTagsOnly: Boolean?,
        showCommands: Boolean?,
        requireFreshTags: Boolean?,
    ) {
        val baseFlags = if (showCommands == true) listOf("--show-commands") else emptyList()
        arguments = baseFlags + listOf(
            "all-contribution-data",
            "--output-file=$outputFile",
            projectDir,
        ) + listOfNotNull(
            label?.let { "--label=$it" },
            majorRegex?.let { "--major-regex=$it" },
            minorRegex?.let { "--minor-regex=$it" },
            patchRegex?.let { "--patch-regex=$it" },
            noneRegex?.let { "--none-regex=$it" },
            storyRegex?.let { "--story-id-regex=$it" },
            easeRegex?.let { "--ease-regex=$it" },
            tagRegex?.let { "--tag-regex=$it" },
            annotatedTagsOnly?.let { if (it) "--annotated-tags-only" else "--no-annotated-tags-only" },
            requireFreshTags?.let { if (it) "--require-fresh-tags" else "--no-require-fresh-tags" },
            versionRegex?.let { "--version-regex=$it" },
        )
    }

    override fun runAllContributionDataExpectingFailure(): String = cli().test(arguments).stderr

    override fun runAllContributionData(): AllContributionTestSpec.AllContributionDataResult {
        val result = cli().test(arguments)
        result.statusCode.assertIsEqualTo(0, result.output)
        return AllContributionTestSpec.AllContributionDataResult(
            output = result.output,
            data = readFromFile(outputFile) ?: "",
        )
    }

    override fun runRelease(vararg options: String): String {
        val result = cli().test(listOf("release", projectDir, "--format=json") + options)
        result.statusCode.assertIsEqualTo(0, result.output)
        return Json.parseToJsonElement(result.stdout).jsonObject.getValue("data").toString()
    }

    override fun verifyOutput(result: AllContributionTestSpec.AllContributionDataResult) {
        result.output.lines().filterNot { it.startsWith("WARNING: ") }.joinToString("\n")
            .assertIsEqualTo("Data written to ${outputFile}\n")
    }

    @Test
    fun namedReleaseMatchesItsHistoryEntryAndReadsOnlyThatLogRange() = setup(object {
        lateinit var first: String
        lateinit var second: String
    }) {
        val git = initializeGitRepo(listOf("first"))
        first = git.headCommitId()
        git.newAnnotatedTag("v1", "HEAD", "Ada", "ada@example.org")
        git.commit("second [TOOL-2]", "Bob", "bob@example.org", "Bob", "bob@example.org")
        second = git.headCommitId()
        git.newAnnotatedTag("v2", "HEAD", "Ada", "ada@example.org")
        git.commit("later [TOOL-3]", "Jane", "jane@example.org", "Jane", "jane@example.org")
        """{"releaseTag":"v2","includeCommitIds":false}""".writeToFile("$projectDir/.digger")
    } exercise {
        cli().test(listOf("--show-commands", "release", projectDir, "--include-commit-ids")) to
            cli().test(listOf("all-contribution-data", projectDir, "--include-commit-ids", "--format=json"))
    } verify { (release, history) ->
        release.statusCode.assertIsEqualTo(0, release.output)
        history.statusCode.assertIsEqualTo(0, history.output)
        val selected = Json.parseToJsonElement(release.stdout).jsonObject.getValue("data").jsonObject
        val all = Json.parseToJsonElement(history.stdout).jsonObject.getValue("data").jsonArray
        selected.assertIsEqualTo(all.single { it.jsonObject["tagName"]?.jsonPrimitive?.content == "v2" }.jsonObject)
        selected["commitIds"]?.jsonArray?.map { it.jsonPrimitive.content }.assertIsEqualTo(listOf(second))
        release.stderr.lines().count { "git ls-remote" in it }.assertIsEqualTo(1, release.stderr)
        val log = release.stderr.lines().single { "git --no-pager log " in it }
        log.endsWith("^$first $second").assertIsEqualTo(true, log)
    }

    @Test
    fun configuredAuthorProjectionExcludesPendingWorkAndStoryDetails() = setup(object {}) {
        val git = initializeGitRepo(listOf("first [TOOL-1]"))
        git.newAnnotatedTag("v1", "HEAD", "Ada", "ada@example.org")
        git.commit("pending [TOOL-2]", "Jane", "jane@example.org", "Jane", "jane@example.org")
        """{"releaseTag":"v1","releaseOnly":"authors"}""".writeToFile("$projectDir/.digger")
    } exercise {
        runRelease()
    } verify { output ->
        val report = Json.parseToJsonElement(output).jsonObject
        report.keys.assertIsEqualTo(setOf("tagName", "lastCommit", "authors"))
        report["authors"]?.jsonArray?.map { it.jsonPrimitive.content }.assertIsEqualTo(defaultAuthors)
    }

    @Test
    fun pendingWindowWithoutStoriesReturnsAnEmptyListAndItsHead() = setup(object {
        lateinit var head: String
    }) {
        head = initializeGitRepo(listOf("pending")).headCommitId()
    } exercise {
        runRelease("--only=stories")
    } verify { output ->
        val report = Json.parseToJsonElement(output).jsonObject
        report.keys.assertIsEqualTo(setOf("lastCommit", "storyIds"))
        report["lastCommit"]?.jsonPrimitive?.content.assertIsEqualTo(head)
        report["storyIds"]?.jsonArray?.size.assertIsEqualTo(0)
    }

    @Test
    fun mistypedProjectionFailsBeforeTryingToReachThePublisher() = setup(object {}) {
        initializeGitRepo(listOf("pending")).addRemote("offline", "$projectDir/unavailable")
    } exercise {
        cli().test(listOf("--show-commands", "release", projectDir, "--only=story", "--require-fresh-tags", "--tag-remote=offline"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("INVALID_PROJECTION")
        result.stderr.contains("ls-remote").assertIsEqualTo(false)
    }

    @Test
    fun missingReleaseCannotFallBackToPendingCredits() = setup(object {}) {
        initializeGitRepo(listOf("pending [TOOL-4]"))
    } exercise {
        cli().test(listOf("release", projectDir, "--tag=absent"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("UNKNOWN_RELEASE")
        response["data"].assertIsEqualTo(null)
    }

    @Test
    fun namedReleaseRejectsIncompleteHistoryEvenWithTheTargetTag() = setup(object {}) {
        val git = initializeGitRepo(listOf("first", "second"))
        git.newAnnotatedTag("v2", "HEAD", "Ada", "ada@example.org")
        git.headCommitId().writeToFile("$projectDir/.git/shallow")
    } exercise {
        cli().test(listOf("release", projectDir, "--tag=v2"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("SHALLOW_HISTORY")
        response["data"].assertIsEqualTo(null)
    }

    @Test
    fun untaggedPublisherAllowsAllCreditsAfterOneQuery() = setup(object {}) {
        initializeGitRepo(listOf("first"))
    } exercise {
        cli().test(listOf("--show-commands", "all-contribution-data", projectDir, "--require-fresh-tags", "--format=json"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.stderr.lines().count { "git ls-remote" in it }.assertIsEqualTo(1)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["data"]
            ?.jsonArray
            ?.single()
            ?.jsonObject
            ?.get("commitCount")
            ?.jsonPrimitive
            ?.int
            .assertIsEqualTo(1)
    }

    @Test
    fun explicitFalseKeepsAllCreditsLocalWithAnUnavailablePublisher() = setup(object {}) {
        initializeGitRepo(listOf("first")).addRemote("offline", "$projectDir/unavailable")
        """{"requireFreshTags":false,"tagRemote":"offline"}""".writeToFile("$projectDir/.digger")
    } exercise {
        cli().test(listOf("--show-commands", "all-contribution-data", projectDir, "--format=json"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.stderr.contains("ls-remote").assertIsEqualTo(false)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["data"]?.jsonArray?.size.assertIsEqualTo(1)
    }

    @Test
    fun unavailablePublisherFailsAsJsonWithoutCredits() = setup(object {}) {
        initializeGitRepo(listOf("first")).addRemote("offline", "$projectDir/unavailable")
        """{"tagRemote":"offline"}""".writeToFile("$projectDir/.digger")
    } exercise {
        cli().test(listOf("all-contribution-data", projectDir, "--format=json"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_PUBLISHER_UNAVAILABLE")
        response["error"]?.jsonPrimitive?.content?.contains("offline").assertIsEqualTo(true)
        response["data"].assertIsEqualTo(null)
    }

    @Test
    fun shallowJsonReportKeepsWarningOnStderrAndPartialDataOnStdout() = setup(object {}) {
        val git = initializeGitRepo(commits = listOf("Hidden", "Visible"))
        git.headCommitId().writeToFile("$projectDir/.git/shallow")
    } exercise {
        cli().test(listOf("all-contribution-data", "--format=json", projectDir))
    } verify { result ->
        result.assertShallowWarningAndReadJsonData()
            ?.jsonArray
            ?.singleOrNull()
            ?.jsonObject
            ?.get("commitCount")
            ?.jsonPrimitive
            ?.int
            .assertIsEqualTo(1)
    }

    @Test
    fun withFormatTextPreservesCurrentBehavior() = setup(object {
        val commits = listOf("[major] initial commit", "[minor] add feature")
    }) {
        initializeGitRepo(commits = commits)
        arguments = listOf(
            "--format=text",
            "--output-file=$outputFile",
            projectDir,
        )
    } exercise {
        AllContributionData().test(arguments)
    } verify { result ->
        result.statusCode.assertIsEqualTo(0)
        result.output.contains("Data written to").assertIsEqualTo(true, "Expected text mode to write to file")
        val fileContent = readFromFile(outputFile)
        assertNotNull(fileContent, "Expected file to be written in text mode")
    }

    @Test
    fun withInvalidFormatShowsAvailableOptions() = setup(object {
        val commits = listOf("[major] initial commit")
    }) {
        initializeGitRepo(commits = commits)
        arguments = listOf(
            "--format=yaml",
            projectDir,
        )
    } exercise {
        AllContributionData().test(arguments)
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, "Command should fail with invalid format")
        result.output.contains("text", ignoreCase = true).assertIsEqualTo(
            true,
            "Error should mention 'text' option. Output: ${result.output}",
        )
        result.output.contains("json", ignoreCase = true).assertIsEqualTo(
            true,
            "Error should mention 'json' option. Output: ${result.output}",
        )
    }

    @Test
    fun helpExplainsTagBasedBoundariesAndOutputShape() = setup(object {
        val command = cli()
    }) exercise {
        command.test("all-contribution-data --help")
    } verify { result ->
        result.output.contains("tag boundaries").assertIsEqualTo(
            true,
            "Help should explain tag-based contribution boundaries",
        )
        result.output.contains("data[]").assertIsEqualTo(
            true,
            "Help should describe output array structure in json mode",
        )
    }

    @Test
    fun helpTextDocumentsEveryOutputFormatEnumForAllContributionData() = setup(object {
        val command = cli()
    }) exercise {
        command.test("all-contribution-data --help")
    } verify { result ->
        val undocumentedFormats = OutputFormat.entries.filterNot { format ->
            result.output.contains(format.name.lowercase())
        }
        undocumentedFormats.assertIsEqualTo(
            emptyList(),
            "Help must document every OutputFormat enum value. Missing: $undocumentedFormats",
        )
    }
}
