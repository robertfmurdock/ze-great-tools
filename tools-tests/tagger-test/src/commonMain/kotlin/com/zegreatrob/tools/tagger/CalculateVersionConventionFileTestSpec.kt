package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.test.git.addCommitWithMessage
import com.zegreatrob.tools.test.git.conventionalCommitConfig
import kotlin.test.Test

interface CalculateVersionConventionFileTestSpec : CalculateVersionTestSpec {

    private fun writeConventionFile(fileName: String, contents: String) = contents.writeToFile("$projectDir/$fileName")

    private fun initializeRepoWithFeatureCommit() = initializeGitRepo(
        commits = listOf("initial", "feat: improve login"),
        initialTag = "1.2.3",
    )

    private fun TestResult.version() = (this as? TestResult.Success)?.message ?: this

    @Test
    fun defaultNullRevertPatternKeepsMajorEvenWhenNoneRevertNamesIt() = setup(object {}) {
        configureWithDefaults()
        val git = initializeGitRepo(listOf("initial", "[minor] add API", "[major] remove API"), initialTag = "1.2.3")
        git.addCommitWithMessage("[none] restore API\n\nThis reverts commit ${git.headCommitId()}.")
        git.fetch()
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("2.0.0")
    }

    @Test
    fun sharedRevertPatternCancelsMajorAndItsQuotedMarkerLeavingMinor() = setup(object {}) {
        configureWithDefaults()
        val git = initializeGitRepo(listOf("initial", "[minor] add API", "[major] remove API"), initialTag = "1.2.3")
        val target = git.headCommitId()
        writeConventionFile(".zgt", """{"revertRegex":"^This reverts commit (?<commitId>[0-9a-f]+)[.]$"}""")
        git.add(".zgt")
        git.addCommitWithMessage("Revert \"[major] remove API\"\n\nThis reverts commit $target.")
        git.fetch()
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.3.0")
    }

    @Test
    fun sharedConventionalConfigPrioritizesBreakingFeatureHeader() = setup(object {}) {
        configureWithDefaults()
        initializeGitRepo(commits = listOf("initial", "feat(api)!: remove legacy endpoint"), initialTag = "1.2.3")
        writeConventionFile(".ze-great-tools", conventionalCommitConfig)
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("2.0.0-SNAPSHOT")
    }

    @Test
    fun sharedConventionalConfigRecognizesBreakingFooter() = setup(object {}) {
        configureWithDefaults()
        initializeGitRepo(
            commits = listOf("initial", "fix(api): remove legacy endpoint\n\nBREAKING CHANGE: update clients"),
            initialTag = "1.2.3",
        )
        writeConventionFile(".ze-great-tools", conventionalCommitConfig)
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("2.0.0-SNAPSHOT")
    }

    @Test
    fun sharedConventionalConfigKeepsVersionForDocsOnly() = setup(object {}) {
        configureWithDefaults()
        initializeGitRepo(commits = listOf("initial", "docs(api): describe migration"), initialTag = "1.2.3")
        writeConventionFile(".ze-great-tools", conventionalCommitConfig)
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.2.3-SNAPSHOT")
    }

    @Test
    fun sharedFileConfiguresCommitConventions() = setup(object {}) {
        configureWithDefaults()
        initializeRepoWithFeatureCommit()
        writeConventionFile(".ze-great-tools", """{"minorRegex":"feat:","storyIdRegex":"(?<storyId>.*)"}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.3.0-SNAPSHOT")
    }

    @Test
    fun sharedFilePatternsIgnoreCase() = setup(object {}) {
        configureWithDefaults()
        initializeGitRepo(commits = listOf("initial", "FEAT: improve login"), initialTag = "1.2.3")
        writeConventionFile(".zgt", """{"minorRegex":"feat:"}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.3.0-SNAPSHOT")
    }

    @Test
    fun sharedFileConfiguresTaggerOnlySettings() = setup(object {}) {
        configureWithDefaults()
        initializeGitRepo(commits = listOf("initial", "improve login"), initialTag = "1.2.3")
        writeConventionFile(".zgt", """{"implicitPatch":false,"storyIdRegex":"(?<storyId>.*)"}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.2.3-SNAPSHOT")
    }

    @Test
    fun configuredSettingTakesPrecedenceOverSharedFile() = setup(object {}) {
        configureWithOverrides(implicitPatch = false)
        initializeGitRepo(commits = listOf("initial", "improve login"), initialTag = "1.2.3")
        writeConventionFile(".zgt", """{"implicitPatch":true}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.2.3-SNAPSHOT")
    }

    @Test
    fun diggerFileConfiguresCommitConventions() = setup(object {}) {
        configureWithDefaults()
        initializeRepoWithFeatureCommit()
        writeConventionFile(".digger", """{"minorRegex":"feat:","storyIdRegex":"(?<storyId>.*)"}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.3.0-SNAPSHOT")
    }

    @Test
    fun diggerFileVersionRegexConfiguresTagger() = setup(object {}) {
        configureWithDefaults()
        initializeRepoWithFeatureCommit()
        writeConventionFile(".digger", """{"versionRegex":"(?<major>BIG)|(?<minor>feat:)|(?<patch>FIX)|(?<none>NOPE)"}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.3.0-SNAPSHOT")
    }

    @Test
    fun diggerFileDoesNotConfigureTaggerOnlySettings() = setup(object {}) {
        configureWithDefaults()
        initializeGitRepo(commits = listOf("initial", "improve login"), initialTag = "1.2.3")
        writeConventionFile(".digger", """{"implicitPatch":false}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.2.4-SNAPSHOT")
    }

    @Test
    fun configuredRegexTakesPrecedenceOverDiggerFile() = setup(object {}) {
        configureWithOverrides(minorRegex = "feat:")
        initializeRepoWithFeatureCommit()
        writeConventionFile(".digger", """{"minorRegex":"bug:"}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.3.0-SNAPSHOT")
    }

    @Test
    fun configuredRegexTakesPrecedenceOverSharedFile() = setup(object {}) {
        configureWithOverrides(minorRegex = "feat:")
        initializeRepoWithFeatureCommit()
        writeConventionFile(".ze-great-tools", """{"minorRegex":"bug:"}""")
    } exercise {
        execute()
    } verify { result ->
        result.version().assertIsEqualTo("1.3.0-SNAPSHOT")
    }

    @Test
    fun multipleSharedFilesAreRejected() = setup(object {}) {
        configureWithDefaults()
        initializeRepoWithFeatureCommit()
        writeConventionFile(".zgt", """{"minorRegex":"feat:"}""")
        writeConventionFile(".ze-great-tools", """{"minorRegex":"bug:"}""")
    } exercise {
        execute()
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().reason
            .contains("Found multiple shared convention files (.ze-great-tools, .zgt). Keep only one.")
            .assertIsEqualTo(true, "$result")
    }

    @Test
    fun invalidDiggerFileIsRejected() = setup(object {}) {
        configureWithDefaults()
        initializeRepoWithFeatureCommit()
        writeConventionFile(".digger", "not json")
    } exercise {
        execute()
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().reason
            .contains("Failed to parse .digger file:")
            .assertIsEqualTo(true, "$result")
    }
}
