package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.CurrentContributionTestSpec
import com.zegreatrob.tools.digger.core.SemverType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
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
        showCommands: Boolean?,
    ) {
        val baseFlags = if (showCommands == true) listOf("--show-commands") else emptyList()
        arguments = baseFlags + listOf(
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
        )
    }

    override fun runCurrentContributionData(): CurrentContributionTestSpec.CurrentContributionDataResult {
        val output = CurrentContributionData().test(arguments).output
        return CurrentContributionTestSpec.CurrentContributionDataResult(
            output = output,
            data = readFromFile(outputFile) ?: "",
        )
    }

    override fun verifyOutput(result: CurrentContributionTestSpec.CurrentContributionDataResult) {
        result.output.assertIsEqualTo("Data written to ${outputFile}\n")
    }

    @Test
    fun diggerFileConfiguresCurrentContribution() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login TICKET-75 -4-"))
        """{"minorRegex":"feat:","storyIdRegex":"(?<storyId>TICKET-[0-9]+)"}"""
            .writeToFile("$projectDir/.digger")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
        data.storyId.assertIsEqualTo("TICKET-75")
    }

    @Test
    fun sharedFileConfiguresCommitConventions() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"feat:","releaseBranch":"main"}""".writeToFile("$projectDir/.ze-great-tools")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun zegreattoolsFileIsASharedFile() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"feat:"}""".writeToFile("$projectDir/.zegreattools")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun zgtFileIsASharedFile() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"feat:"}""".writeToFile("$projectDir/.zgt")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun sharedFileDoesNotConfigureDiggerOnlySettings() = setup(object {}) {
        initializeGitRepo(commits = listOf("improve login TICKET-75"))
        """{"storyIdRegex":"(?<storyId>TICKET-[0-9]+)"}""".writeToFile("$projectDir/.ze-great-tools")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.storyId.assertIsEqualTo(null)
    }

    @Test
    fun taggerFileConfiguresCommitConventions() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"feat:","releaseBranch":"main"}""".writeToFile("$projectDir/.tagger")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun diggerFileTakesPrecedenceOverTaggerFile() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"feat:"}""".writeToFile("$projectDir/.digger")
        """{"minorRegex":"bug:"}""".writeToFile("$projectDir/.tagger")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun taggerFileTakesPrecedenceOverSharedFile() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"feat:"}""".writeToFile("$projectDir/.tagger")
        """{"minorRegex":"bug:"}""".writeToFile("$projectDir/.zgt")
    } exercise {
        runJsonCurrentContribution()
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun explicitRegexOverridesDiggerFile() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"bug:"}""".writeToFile("$projectDir/.digger")
    } exercise {
        runJsonCurrentContribution("--minor-regex=feat:")
    } verify { data ->
        data.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun multipleSharedFilesAreRejected() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        """{"minorRegex":"feat:"}""".writeToFile("$projectDir/.zgt")
        """{"minorRegex":"bug:"}""".writeToFile("$projectDir/.ze-great-tools")
    } exercise {
        CurrentContributionData().test(listOf("--format=json", projectDir))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        result.stderr.trim()
            .assertIsEqualTo("Found multiple shared convention files (.ze-great-tools, .zgt). Keep only one.")
    }

    @Test
    fun invalidDiggerFileIsRejected() = setup(object {}) {
        initializeGitRepo(commits = listOf("feat: improve login"))
        "not json".writeToFile("$projectDir/.digger")
    } exercise {
        CurrentContributionData().test(listOf("--format=json", projectDir))
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        result.stderr.startsWith("Failed to parse .digger file:")
            .assertIsEqualTo(true, result.stderr)
    }

    private fun runJsonCurrentContribution(vararg options: String): ContributionFields {
        val result = CurrentContributionData().test(listOf("--format=json", *options, projectDir))
        val data = Json.parseToJsonElement(result.stdout).jsonObject["data"]?.jsonObject
        return ContributionFields(
            semver = data?.get("semver")?.jsonPrimitive?.contentOrNull,
            storyId = data?.get("storyId")?.jsonPrimitive?.contentOrNull,
        )
    }

    private data class ContributionFields(val semver: String?, val storyId: String?)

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
