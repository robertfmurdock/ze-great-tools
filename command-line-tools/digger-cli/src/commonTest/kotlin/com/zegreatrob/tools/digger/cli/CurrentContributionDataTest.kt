package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.CurrentContributionTestSpec
import com.zegreatrob.tools.digger.core.SemverType
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertNotNull

class CurrentContributionDataTest : CurrentContributionTestSpec {

    override lateinit var projectDir: String
    private val outputFile: String get() = "$projectDir/temp-file.json"
    override val addFileNames: Set<String> = emptySet()
    private lateinit var arguments: List<String>

    override fun setupWithDefaults() {
        arguments = listOf(
            "current-contribution-data",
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
            "current-contribution-data",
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

    override fun runCurrentContributionData(): CurrentContributionTestSpec.CurrentContributionDataResult {
        val result = cli().test(arguments)
        result.statusCode.assertIsEqualTo(0, result.output)
        return CurrentContributionTestSpec.CurrentContributionDataResult(
            output = result.output,
            data = readFromFile(outputFile) ?: "",
        )
    }

    override fun verifyOutput(result: CurrentContributionTestSpec.CurrentContributionDataResult) {
        result.output.lines().filterNot { it.startsWith("WARNING: ") }.joinToString("\n")
            .assertIsEqualTo("Data written to ${outputFile}\n")
    }

    override fun runCurrentContributionDataExpectingFailure(): String = cli().test(arguments).stderr

    @Test
    fun authenticationFailureExplainsCredentialsWithoutEchoingSensitiveGitOutput() = setup(object {
        val sensitive = "private-url-placeholder"
    }) {
        val git = initializeGitRepo(listOf("first"))
        git.config("protocol.ext.allow", "always")
        val transport = "echo Authentication failed for $sensitive >&2".replace(" ", "% ")
        git.addRemote("denied", "ext::sh -c $transport")
    } exercise {
        cli().test(listOf("current-contribution-data", projectDir, "--require-fresh-tags", "--tag-remote=denied", "--format=json"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_AUTHENTICATION_FAILED")
        response["error"]?.jsonPrimitive?.content?.contains("noninteractive Git credentials").assertIsEqualTo(true)
        result.output.contains(sensitive).assertIsEqualTo(false)
    }

    @Test
    fun reannotatedAndLocalOnlyTagsFailAsJsonEvenAtSameCommit() = setup(object {
        val publisher = createTempDirectory()
    }) {
        val git = initializeGitRepo(listOf("first"))
        git.newAnnotatedTag("v1", "HEAD", "Ada", "ada@example.org")
        runProcess(listOf("git", "clone", "--bare", ".", publisher), projectDir)
        git.addRemote("releases", publisher)
        runProcess(listOf("git", "tag", "-d", "v1"), projectDir)
        git.newAnnotatedTag("v1", "HEAD", "Bob", "bob@example.org")
        runProcess(listOf("git", "tag", "v2"), projectDir)
        """{"requireFreshTags":false,"tagRemote":"origin"}""".writeToFile("$projectDir/.digger")
    } exercise {
        cli().test(listOf("current-contribution-data", projectDir, "--format=json", "--require-fresh-tags", "--tag-remote=releases"))
    } verifyAnd { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["status"]?.jsonPrimitive?.content.assertIsEqualTo("error")
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_MISMATCH")
        response["data"].assertIsEqualTo(null)
        val message = response["error"]?.jsonPrimitive?.content
        message?.contains("different tag objects: v1").assertIsEqualTo(true)
        message?.contains("local only: v2").assertIsEqualTo(true)
    } teardown {
        removeDirectory(publisher)
    }

    @Test
    fun annotatedOnlyDetectsTypeChangesOnEitherSideBeforeReturningCredits() = setup(object {
        val publisher = createTempDirectory()
    }) {
        val git = initializeGitRepo(listOf("first"))
        git.newAnnotatedTag("v1", "HEAD", "Ada", "ada@example.org")
        runProcess(listOf("git", "tag", "v2"), projectDir)
        git.newAnnotatedTag("excluded", "HEAD", "Ada", "ada@example.org")
        runProcess(listOf("git", "clone", "--bare", ".", publisher), projectDir)
        git.addRemote("releases", publisher)
        runProcess(listOf("git", "tag", "-d", "v1", "v2", "excluded"), projectDir)
        runProcess(listOf("git", "tag", "v1"), projectDir)
        git.newAnnotatedTag("v2", "HEAD", "Ada", "ada@example.org")
        git.newAnnotatedTag("ignored", "HEAD", "Ada", "ada@example.org")
    } exercise {
        cli().test(
            listOf(
                "--show-commands",
                "current-contribution-data",
                projectDir,
                "--format=json",
                "--require-fresh-tags",
                "--tag-remote=releases",
                "--tag-regex=v[12]",
                "--annotated-tags-only",
            ),
        )
    } verifyAnd { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        result.stderr.lines().count { "git ls-remote" in it }.assertIsEqualTo(1)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_MISMATCH")
        response["data"].assertIsEqualTo(null)
        response["error"]?.jsonPrimitive?.content
            ?.contains("(missing locally: v1; local only: v2)")
            .assertIsEqualTo(true, result.output)
    } teardown {
        removeDirectory(publisher)
    }

    @Test
    fun multipleRemotesRequirePublisherSelectionBeforeContact() = setup(object {}) {
        initializeGitRepo(listOf("first")).addRemote("other", "$projectDir/unavailable")
    } exercise {
        cli().test(listOf("--show-commands", "current-contribution-data", projectDir, "--require-fresh-tags", "--format=json"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_VERIFICATION_FAILED")
        response["error"]?.jsonPrimitive?.content?.contains("--tag-remote").assertIsEqualTo(true)
        result.stderr.contains("ls-remote").assertIsEqualTo(false)
    }

    @Test
    fun disablingConfiguredVerificationAvoidsRemoteAccess() = setup(object {}) {
        initializeGitRepo(listOf("first"))
        """{"requireFreshTags":true}""".writeToFile("$projectDir/.digger")
    } exercise {
        cli().test(listOf("--show-commands", "current-contribution-data", projectDir, "--no-require-fresh-tags", "--format=json"))
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.stderr.contains("ls-remote").assertIsEqualTo(false)
    }

    @Test
    fun withFormatJsonOutputsValidJson() = setup(object {
        val commits = listOf("[major] initial commit", "[minor] add feature")
    }) {
        initializeGitRepo(commits = commits)
        arguments = listOf(
            "--format=json",
            projectDir,
        )
    } exercise {
        CurrentContributionData().test(arguments)
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, "Command failed. Stdout: ${result.stdout}\nStderr: ${result.stderr}")

        val json = Json.parseToJsonElement(result.stdout)
        json.jsonObject["status"]?.jsonPrimitive?.content.assertIsEqualTo("success")
        assertNotNull(json.jsonObject["data"], "Expected data field in JSON output")
    }

    @Test
    fun shallowJsonReportKeepsWarningOnStderrAndPartialDataOnStdout() = setup(object {}) {
        val git = initializeGitRepo(commits = listOf("Hidden", "Visible"))
        git.headCommitId().writeToFile("$projectDir/.git/shallow")
    } exercise {
        cli().test(listOf("current-contribution-data", "--format=json", projectDir))
    } verify { result ->
        result.assertShallowWarningAndReadJsonData()
            ?.jsonObject
            ?.get("commitCount")
            ?.jsonPrimitive
            ?.int
            .assertIsEqualTo(1)
    }

    @Test
    fun generatedSettingsFileKeepsDefaultBehavior() = setup(object {
        val runArguments = listOf("--output-file=$outputFile", projectDir)
    }) {
        initializeGitRepo(commits = listOf("init", "[MINOR] improve login -3-", "[Patch] [TICKET-75] fix login"))
    } exercise {
        CurrentContributionData().test(runArguments)
        val withoutFile = readFromFile(outputFile)
        cli().test(listOf("generate-settings-file", "--file"), envvars = mapOf("PWD" to projectDir))
        CurrentContributionData().test(runArguments)
        withoutFile to readFromFile(outputFile)
    } verify { (withoutFile, withFile) ->
        readFromFile("$projectDir/.digger")
            ?.contains("\"label\": null")
            .assertIsEqualTo(true, "Expected the generated file to carry explicit nulls")
        withFile.assertIsEqualTo(withoutFile)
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
        CurrentContributionData().test(arguments)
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
        CurrentContributionData().test(arguments)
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
    fun helpExplainsContributionFields() = setup(object {
        val command = cli()
    }) exercise {
        command.test("current-contribution-data --help")
    } verify { result ->
        result.output.contains("storyId").assertIsEqualTo(true, "Help should explain storyId field")
        result.output.contains("semver").assertIsEqualTo(true, "Help should explain semver field")
        result.output.contains("ease").assertIsEqualTo(true, "Help should explain ease field")
        result.output.contains("Fields in the resulting contribution object").assertIsEqualTo(
            true,
            "Help should include contribution field explanation section",
        )
    }

    @Test
    fun helpShowsRegexAndCiUsageGuidance() = setup(object {
        val command = cli()
    }) exercise {
        command.test("current-contribution-data --help")
    } verify { result ->
        result.output.contains("ISO 8601").assertIsEqualTo(true, "Help should document date/time format")
        result.output.contains("--story-id-regex").assertIsEqualTo(
            true,
            "Help should mention regex customization options",
        )
        result.output.contains("STORY_ID=").assertIsEqualTo(
            true,
            "Help should include actionable CI/script example",
        )
    }

    @Test
    fun helpTextDocumentsEveryOutputFormatEnumForCurrentContributionData() = setup(object {
        val command = cli()
    }) exercise {
        command.test("current-contribution-data --help")
    } verify { result ->
        val undocumentedFormats = OutputFormat.entries.filterNot { format ->
            result.output.contains(format.name.lowercase())
        }
        undocumentedFormats.assertIsEqualTo(
            emptyList(),
            "Help must document every OutputFormat enum value. Missing: $undocumentedFormats",
        )
    }

    @Test
    fun helpTextDocumentsEverySemverTypeEnum() = setup(object {
        val command = cli()
    }) exercise {
        command.test("current-contribution-data --help")
    } verify { result ->
        val undocumentedSemverTypes = SemverType.entries.filterNot { semverType ->
            result.output.contains(semverType.name.lowercase())
        }
        undocumentedSemverTypes.assertIsEqualTo(
            emptyList(),
            "Help must document every SemverType enum value. Missing: $undocumentedSemverTypes",
        )
    }
}
