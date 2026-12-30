package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.async.asyncSetup
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.TagRef
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.conventions.ConventionTool
import com.zegreatrob.tools.conventions.generateSettingsFile
import com.zegreatrob.tools.digger.json.ContributionParser.parseContribution
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.diggerDefaultConfig
import com.zegreatrob.tools.digger.model.Contribution
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.tagger.json.runtimeDefaultConfig
import com.zegreatrob.tools.test.git.addCommitWithMessage
import com.zegreatrob.tools.test.git.addTag
import com.zegreatrob.tools.test.git.conventionalCommitConfig
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.defaultAuthors
import com.zegreatrob.tools.test.git.getEnvironmentVariable
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.mergeInBranch
import com.zegreatrob.tools.test.git.removeDirectory
import com.zegreatrob.tools.test.git.switchToNewBranch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

private val defaultsJson = Json { encodeDefaults = true }

private const val UNIFIED_REGEX = "(?<major>BIG)|(?<minor>MID)|(?<patch>FIX)|(?<none>NOPE)"

interface CurrentContributionTestSpec : SetupWithOverrides {
    data class CurrentContributionDataResult(
        val output: String,
        val data: String,
    )

    var projectDir: String
    val addFileNames: Set<String>

    fun setupWithDefaults()
    fun runCurrentContributionData(): CurrentContributionDataResult
    fun verifyOutput(result: CurrentContributionDataResult) = Unit
    fun runCurrentContributionDataExpectingFailure(): String
    private fun <C : Any> longAsyncSetup(
        context: C,
        additionalActions: suspend C.() -> Unit = {},
    ) = asyncSetup(
        context,
        timeoutMs = 180_000,
        additionalActions = additionalActions,
    )

    @BeforeTest
    fun setupProjectDir() {
        projectDir = createTempDirectory()
    }

    @AfterTest
    fun tearDown() {
        removeDirectory(projectDir)
    }

    @BeforeTest
    fun checkPrerequisites() {
        getEnvironmentVariable("GIT_CONFIG_GLOBAL").assertIsEqualTo(
            "/dev/null",
            "Ensure this is set for the test to work as intended",
        )
        getEnvironmentVariable("GIT_CONFIG_SYSTEM").assertIsEqualTo(
            "/dev/null",
            "Ensure this is set for the test to work as intended",
        )
    }

    @Test
    fun clonedLightweightV1DividesCreditsUnlessAnnotatedOnlyEvenWithVerification() = longAsyncSetup(object {
        val root = createTempDirectory()
        val bob = ReleaseCredit("v2", listOf("bob@example.org"), listOf("TOOL-2"), hasTagDate = true)
        val both = ReleaseCredit("v2", listOf("ada@example.org", "bob@example.org"), listOf("TOOL-1", "TOOL-2"), hasTagDate = true)
    }) {
        cloneReleases(root, projectDir, lightweight = true)
    } exercise {
        fun reports() = localAndVerifiedReports(projectDir) { listOfNotNull(parseContribution(runCurrentContributionData().data)) }
        val lightweight = reports()
        replaceLightweightV1WithAnnotationAtSameCommit(projectDir)
        lightweight to reports()
    } verifyAnd { (lightweight, annotated) ->
        val split = listOf(bob)
        lightweight.assertBoth(
            ReleaseReports(defaults = split, explicitFalseOverTrue = split, explicitTrueOverFalse = listOf(both)),
        )
        annotated.assertBoth(
            ReleaseReports(defaults = split, explicitFalseOverTrue = split, explicitTrueOverFalse = split),
        )
    } teardown {
        removeDirectory(root)
    }

    @Test
    fun clonedLightweightHeadUsesFirstAliasAndExcludesPreviousRelease() = longAsyncSetup(object {
        val root = createTempDirectory()
    }) {
        cloneReleases(root, projectDir, lightweight = false)
        runProcess(listOf("git", "tag", "-d", "v2"), projectDir)
        runProcess(listOf("git", "tag", "z-head"), projectDir)
        runProcess(listOf("git", "tag", "z-other"), projectDir)
        setupWithDefaults()
    } exercise {
        runCurrentContributionData()
    } verifyAnd { result ->
        val current = parseContribution(result.data)
        current?.tagName.assertIsEqualTo("z-head")
        current?.tagDateTime.assertIsEqualTo(null)
        current?.authors.assertIsEqualTo(listOf("bob@example.org"))
        current?.storyIds.assertIsEqualTo(listOf("TOOL-2"))
    } teardown {
        removeDirectory(root)
    }

    @Test
    fun onlyAnnotatedModeIgnoresLocalAndPublisherOnlyLightweightTags() = longAsyncSetup(object {
        val root = createTempDirectory()
    }) {
        cloneReleases(root, projectDir)
        runProcess(listOf("git", "tag", "-d", "v1"), projectDir)
        runProcess(listOf("git", "tag", "local", "HEAD^"), projectDir)
        """{"requireFreshTags":true}""".writeToFile("$projectDir/.digger")
        setupWithDefaults()
    } exercise {
        val failure = runCurrentContributionDataExpectingFailure()
        """{"annotatedTagsOnly":true,"requireFreshTags":true}""".writeToFile("$projectDir/.digger")
        failure to runCurrentContributionData()
    } verifyAnd { (failure, result) ->
        failure.contains("missing locally: v1; local only: local").assertIsEqualTo(true, failure)
        val current = parseContribution(result.data)
        current?.tagName.assertIsEqualTo("v2")
        current?.authors.assertIsEqualTo(listOf("ada@example.org", "bob@example.org"))
        current?.storyIds.assertIsEqualTo(listOf("TOOL-1", "TOOL-2"))
    } teardown {
        removeDirectory(root)
    }

    @Test
    fun missingReleaseBlocksCurrentUntilRestoringOnlyV1() = longAsyncSetup(object {
        val origin = createTempDirectory()
    }) {
        setupWithDefaults()
        publishReleasesAndRemoveLocalV1(origin, projectDir)
    } exercise {
        val failure = runCurrentContributionDataExpectingFailure()
        restoreV1(projectDir)
        failure to runCurrentContributionData()
    } verifyAnd { (failure, restored) ->
        failure.contains("missing locally: v1").assertIsEqualTo(true, failure)
        val current = parseContribution(restored.data)
        current?.tagName.assertIsEqualTo("v2")
        current?.authors.assertIsEqualTo(listOf("bob@example.org"))
        current?.storyIds.assertIsEqualTo(listOf("TOOL-2"))
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun omittedFreshTagsSettingWarnsOnceThatVerificationWillBecomeTheDefault() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(directory = projectDir, addFileNames = addFileNames, commits = listOf("first"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.output.freshTagsDefaultChangeWarnings().assertIsEqualTo(1, result.output)
    }

    private fun initializeLocalHistory(vararg commits: String) = initializeGitRepo(
        directory = projectDir,
        remoteUrl = null,
        addFileNames = addFileNames,
        commits = commits.toList(),
    )

    @Test
    fun freshTagsSetInTheSettingsFileDoesNotWarnOfTheDefaultChange() = longAsyncSetup(object {}) {
        setupWithDefaults()
        """{"requireFreshTags":false}""".writeToFile("$projectDir/.digger")
        initializeLocalHistory("first")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.output.freshTagsDefaultChangeWarnings().assertIsEqualTo(0, result.output)
    }

    @Test
    fun freshTagsSetInTheAdapterDoesNotWarnOfTheDefaultChange() = longAsyncSetup(object {}) {
        setupWithOverrides(requireFreshTags = false)
        initializeLocalHistory("first")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.output.freshTagsDefaultChangeWarnings().assertIsEqualTo(0, result.output)
    }

    @Test
    fun shallowReleaseWarnsOnceUntilFetchingHistoryRestoresStoryAndCredit() = longAsyncSetup(object {
        val origin = createTempDirectory()
    }) {
        cloneShallowRelease(origin, projectDir)
        setupWithOverrides(requireFreshTags = false)
    } exercise {
        val shallow = runCurrentContributionData()
        fetchFullHistoryAndTags(projectDir)
        shallow to runCurrentContributionData()
    } verifyAnd { (shallow, restored) ->
        verifyReleaseRecovery(
            parseContribution(shallow.data),
            parseContribution(restored.data),
            shallow.output,
            restored.output,
        )
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun currentContributionDataWillShowAuthorsAndCoAuthorsCaseInsensitive() = longAsyncSetup(object {}) {
        setupWithDefaults()

        initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                """here's a message
                |
                |
                |co-authored-by: First Guy <first@guy.edu>
                |CO-AUTHORED-BY: Second Gui <second@gui.io>
                """.trimMargin(),
            ),
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseCurrentAuthors(result.data).assertIsEqualTo(
            listOf(
                "first@guy.edu",
                "funk@test.io",
                "second@gui.io",
                "test@funk.edu",
            ),
        )
    }

    @Test
    fun whenLabelIsSetWillApplyItToContribution() = longAsyncSetup(object {
        val label = "extraSpecialLabel"
    }) {
        setupWithOverrides(label = label)

        initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf("here's a message"),
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data)?.label.assertIsEqualTo(label)
    }

    @Test
    fun whenLabelIsNotSetWillUseDirectoryName() = longAsyncSetup(object {}) {
        setupWithDefaults()

        initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf("here's a message"),
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data)?.label.assertIsEqualTo(projectDir.split("/").last())
    }

    @Test
    fun whenIncludedCurrentContributionDataWillShowSemverLevel() = longAsyncSetup(object {}) {
        setupWithDefaults()

        initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                """[patch] here's a message
                |
                |
                |co-authored-by: First Guy <first@guy.edu>
                |CO-AUTHORED-BY: Second Gui <second@gui.io>
                """.trimMargin(),
            ),
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseSemver(result.data).assertIsEqualTo("Patch")
        parseStoryIds(result.data).assertIsEqualTo(emptyList())
    }

    @Test
    fun whenCurrentContributionDataIncludesMultipleSemversUsesLargest() = longAsyncSetup(object {}) {
        setupWithDefaults()

        initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                """[major] here's a message
                |
                |
                |co-authored-by: First Guy <first@guy.edu>
                |CO-AUTHORED-BY: Second Gui <second@gui.io>
                """.trimMargin(),
                """[minor] here's a message
                |
                |
                |co-authored-by: First Guy <first@guy.edu>
                |CO-AUTHORED-BY: Second Gui <second@gui.io>
                """.trimMargin(),
            ),
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseSemver(result.data).assertIsEqualTo("Major")
        parseStoryIds(result.data).assertIsEqualTo(emptyList())
    }

    @Test
    fun currentContributionDataWillIncludeAuthorsFromMultipleCommitsAfterLastTag() = longAsyncSetup(object {}) {
        setupWithDefaults()

        initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                """here's a message
                |
                |
                |Co-authored-by: First Guy <first@guy.edu>
                |Co-authored-by: Second Gui <second@gui.io>
                """.trimMargin(),
                """another
                |
                |
                |Co-authored-by: Third Guy <third@guy.edu>
                """.trimMargin(),
                """yet another
                |
                |
                |Co-authored-by: 4th Guy <fourth@guy.edu>
                """.trimMargin(),
            ),
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseCurrentAuthors(result.data).assertIsEqualTo(
            listOf(
                "first@guy.edu",
                "fourth@guy.edu",
                "funk@test.io",
                "second@gui.io",
                "test@funk.edu",
                "third@guy.edu",
            ),
        )
    }

    @Test
    fun currentContributionDataWillIncludeMostRecentTagRangeWhenHeadIsTagged() = longAsyncSetup(object {}) {
        setupWithDefaults()

        val gitAdapter = initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                """here's a message
                |
                |
                |Co-authored-by: First Guy <first@guy.edu>
                |Co-authored-by: Second Gui <second@gui.io>
                """.trimMargin(),
            ),
        )
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        gitAdapter.addTag("earlier")

        gitAdapter.addCommitWithMessage(
            """another
                |
                |
                |Co-authored-by: Third Guy <third@guy.edu>
            """.trimMargin(),
        )
        gitAdapter.addCommitWithMessage(
            """yet another
                |
                |
                |Co-authored-by: 4th Guy <fourth@guy.edu>
            """.trimMargin(),
        )
        gitAdapter.addTag("now")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseCurrentAuthors(result.data).assertIsEqualTo(
            listOf(
                "fourth@guy.edu",
                "funk@test.io",
                "test@funk.edu",
                "third@guy.edu",
            ),
        )
    }

    @Test
    fun whenHeadIsTaggedCurrentContributionIncludesTagNameAndDate() = longAsyncSetup(object {
        lateinit var nowTag: TagRef
    }) {
        setupWithDefaults()

        val gitAdapter = initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                """here's a message
                |
                |
                |Co-authored-by: First Guy <first@guy.edu>
                |Co-authored-by: Second Gui <second@gui.io>
                """.trimMargin(),
            ),
        )
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")
        val writes = GitWriteClock(projectDir, gitAdapter.show("HEAD")!!.dateTime)

        writes.next().addTag("earlier")

        writes.next().addCommitWithMessage(
            """another
                |
                |
                |Co-authored-by: Third Guy <third@guy.edu>
            """.trimMargin(),
        )
        writes.next().addCommitWithMessage(
            """yet another
                |
                |
                |Co-authored-by: 4th Guy <fourth@guy.edu>
            """.trimMargin(),
        )
        nowTag = writes.next().addTag("now")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        val contribution = parseContribution(result.data)
        contribution?.tagName.assertIsEqualTo(nowTag.name)
        contribution?.tagDateTime.assertIsEqualTo(nowTag.dateTime)
    }

    @Test
    fun currentContributionDataWillNotIncludeAuthorsFromCommitsBeforeLastTag() = longAsyncSetup(object {}) {
        setupWithDefaults()

        val gitAdapter = initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                """here's a message
                |
                |
                |Co-authored-by: First Guy <first@guy.edu>
                |Co-authored-by: Second Gui <second@gui.io>
                """.trimMargin(),
            ),
        )
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        gitAdapter.addTag("release")
        gitAdapter.addCommitWithMessage(
            """here's a message
                |
                |
                |Co-authored-by: Third Guy <Third@Guy.edu>
                |Co-authored-by: 4th Gui <fourth@gui.io>
            """.trimMargin(),
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseCurrentAuthors(result.data).assertIsEqualTo(
            listOf(
                "fourth@gui.io",
                "funk@test.io",
                "test@funk.edu",
                "third@guy.edu",
            ),
        )
    }

    @Test
    fun canReplaceMajorRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(majorRegex = ".*(big).*", requireFreshTags = false)

        initializeLocalHistory("[patch] commit 1", "commit (big) 2", "[patch] commit 3")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data)?.semver.assertIsEqualTo("Major")
    }

    @Test
    fun canReplaceMinorRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(minorRegex = ".*mid.*", requireFreshTags = false)

        initializeLocalHistory("[patch] commit 1", "commit (middle) 2", "[patch] commit 3")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data)?.semver.assertIsEqualTo("Minor")
    }

    @Test
    fun canReplacePatchRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(patchRegex = ".*tiny.*", requireFreshTags = false)

        initializeLocalHistory("commit 1", "commit (tiny) 2", "commit 3")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data)?.semver.assertIsEqualTo("Patch")
    }

    @Test
    fun canReplaceNoneRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(noneRegex = ".*(no).*", requireFreshTags = false)

        initializeLocalHistory("commit (no) 1")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data)?.semver.assertIsEqualTo("None")
    }

    @Test
    fun canReplaceStoryRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(storyRegex = ".*-(?<storyId>.*-.*)-.*", requireFreshTags = false)

        initializeLocalHistory("commit -CowDog-99- 1")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        val contribution = parseContribution(result.data)
        contribution?.storyIds.assertIsEqualTo(listOf("CowDog-99"))
    }

    @Test
    fun canReplaceEaseRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(easeRegex = """.*\[(?<ease>[0-5])\].*""", requireFreshTags = false)

        initializeLocalHistory("commit [4] 1")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        val contribution = parseContribution(result.data)
        contribution?.ease.assertIsEqualTo(4)
    }

    @Test
    fun willCountBothMergesAndAllFiveCommitsAcrossNestedBranches() = longAsyncSetup(object {
        lateinit var previousRelease: TagRef
        lateinit var commitIds: List<String>
        lateinit var merge2Commit: CommitRef
        lateinit var secondRelease: TagRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("first"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")
        val writes = GitWriteClock(projectDir, gitAdapter.show("HEAD")!!.dateTime)

        previousRelease = writes.next().addTag("release")
        gitAdapter.switchToNewBranch("branch2")
        secondCommit = writes.next().addCommitWithMessage("second")

        gitAdapter.switchToNewBranch("branch1")
        writes.next().addCommitWithMessage("third")

        gitAdapter.checkout("branch2")
        writes.next().addCommitWithMessage("fourth")
        gitAdapter.checkout("branch1")
        writes.next().addCommitWithMessage("fifth")

        writes.next().mergeInBranch("branch2", "merge1")

        gitAdapter.checkout("master")
        writes.next().addCommitWithMessage("sixth")

        merge2Commit = writes.next().mergeInBranch("branch1", "merge2")
        secondRelease = writes.next().addTag("release2")
        commitIds = runProcess(listOf("git", "rev-list", "release..release2"), projectDir).trim().lines()
        """{"includeCommitIds":true}""".writeToFile("$projectDir/.digger")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data).assertIsEqualTo(
            toContribution(
                lastCommit = merge2Commit,
                firstCommit = secondCommit,
                previousTag = previousRelease,
                expectedCommitCount = 7,
                tag = secondRelease,
                expectedAuthors = defaultAuthors,
            ).copy(commitIds = commitIds),
        )
    }

    @Test
    fun willIgnoreTagsThatDoNotMatchRegex() = longAsyncSetup(object {
        lateinit var previousRelease: TagRef
        lateinit var merge2Commit: CommitRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithOverrides(
            tagRegex = "v(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(?:-((?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\\.(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?",
        )
        val gitAdapter = initializeGitRepo(listOf("first"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")
        val writes = GitWriteClock(projectDir, gitAdapter.show("HEAD")!!.dateTime)

        previousRelease = writes.next().addTag("v1.0.0")
        gitAdapter.switchToNewBranch("branch2")
        secondCommit = writes.next().addCommitWithMessage("second")

        gitAdapter.switchToNewBranch("branch1")
        writes.next().addCommitWithMessage("third")

        gitAdapter.checkout("branch2")
        writes.next().addCommitWithMessage("fourth")
        gitAdapter.checkout("branch1")
        writes.next().addCommitWithMessage("fifth")

        writes.next().mergeInBranch("branch2", "merge1")

        gitAdapter.checkout("master")
        writes.next().addCommitWithMessage("sixth")

        merge2Commit = writes.next().mergeInBranch("branch1", "merge2")
        writes.next().addTag("ignore-me")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data).assertIsEqualTo(
            toContribution(
                lastCommit = merge2Commit,
                firstCommit = secondCommit,
                previousTag = previousRelease,
                expectedCommitCount = 7,
                expectedAuthors = defaultAuthors,
            ),
        )
    }

    @Test
    fun willIncludeBranchCommitsThatPredateThePreviousMainRelease() = longAsyncSetup(object {
        lateinit var secondCommit: CommitRef
        lateinit var previousRelease: TagRef
        lateinit var lastCommit: CommitRef
        lateinit var thirdRelease: TagRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("first"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")
        val writes = GitWriteClock(projectDir, gitAdapter.show("HEAD")!!.dateTime)

        writes.next().addTag("release")
        gitAdapter.switchToNewBranch("branch")
        secondCommit = writes.next().addCommitWithMessage("second")
        gitAdapter.checkout("master")
        writes.next().addCommitWithMessage("third")
        previousRelease = writes.next().addTag("release2")
        gitAdapter.checkout("branch")
        writes.next().addCommitWithMessage("fourth")
        writes.next().addCommitWithMessage("fifth")
        gitAdapter.checkout("master")
        writes.next().mergeInBranch("branch", "merge")
        lastCommit = writes.next().addCommitWithMessage("sixth")
        thirdRelease = writes.next().addTag("release3")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        verifyOutput(result)
        parseContribution(result.data).assertIsEqualTo(
            toContribution(
                lastCommit = lastCommit,
                firstCommit = secondCommit,
                expectedCommitCount = 5,
                tag = thirdRelease,
                previousTag = previousRelease,
                expectedAuthors = defaultAuthors,
            ),
        )
    }

    private fun toContribution(
        lastCommit: CommitRef,
        tag: TagRef? = null,
        previousTag: TagRef? = null,
        firstCommit: CommitRef = lastCommit,
        expectedAuthors: List<String>,
        expectedEase: Int? = null,
        expectedStoryIds: List<String> = emptyList(),
        expectedCommitCount: Int = 1,
        expectedSemver: String? = null,
        expectedLabel: String = projectDir.split("/").last(),
    ) = Contribution(
        lastCommit = lastCommit.id,
        dateTime = lastCommit.dateTime,
        firstCommit = firstCommit.id,
        firstCommitDateTime = firstCommit.dateTime,
        authors = expectedAuthors,
        label = expectedLabel,
        ease = expectedEase,
        storyIds = expectedStoryIds,
        previousTagName = previousTag?.name,
        previousTagCommit = previousTag?.commitId,
        tagName = tag?.name,
        tagDateTime = tag?.dateTime,
        commitCount = expectedCommitCount,
        semver = expectedSemver,
    )
    private fun writeConventionFile(fileName: String, contents: String) = contents.writeToFile("$projectDir/$fileName")

    private val diggerDefaults get() = defaultsJson.encodeToJsonElement(DiggerConfig.serializer(), diggerDefaultConfig).jsonObject

    private val taggerDefaults get() = defaultsJson.encodeToJsonElement(TaggerConfig.serializer(), runtimeDefaultConfig).jsonObject

    private fun generatedSettings(tool: ConventionTool, fileName: String, defaults: JsonObject, existing: String? = null) = tool.generateSettingsFile(fileName, projectDir, defaults, merge = existing != null, version = "3.12.0") { existing }.contents

    private fun CurrentContributionDataResult.semver() = parseContribution(data)?.semver

    @Test
    fun diggerFileConfiguresCurrentContribution() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login TICKET-75"))
        writeConventionFile(".digger", """{"minorRegex":"feat:","storyIdRegex":"(?<storyId>TICKET-[0-9]+)"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        parseContribution(result.data)
            ?.let { it.semver to it.storyIds }
            .assertIsEqualTo("Minor" to listOf("TICKET-75"))
    }

    @Test
    fun generatedDiggerFileKeepsDefaultCreditAndLeavesGitRevertsDisabled() = defaultBehaviorWithFile(".digger") {
        generatedSettings(ConventionTool.DIGGER, ".digger", diggerDefaults)
    }

    @Test
    fun sharedFileGeneratedByTaggerThenDiggerKeepsDefaultCreditAndLeavesGitRevertsDisabled() = defaultBehaviorWithFile(".zgt") {
        val taggerFile = generatedSettings(ConventionTool.TAGGER, ".zgt", taggerDefaults)
        generatedSettings(ConventionTool.DIGGER, ".zgt", diggerDefaults, existing = taggerFile)
    }

    private fun defaultBehaviorWithFile(fileName: String, contents: () -> String) = longAsyncSetup(object {
        val settings = contents()
    }) {
        setupWithDefaults()
        val git = initializeGitRepo(commits = listOf("init", "[Patch] [TICKET-75] fix login", "[MINOR] improve login -3-"))
        git.addCommitWithMessage("[none] undo login improvement\n\nThis reverts commit ${git.headCommitId()}.")
    } exercise {
        val withoutFile = runCurrentContributionData()
        writeConventionFile(fileName, settings)
        withoutFile to runCurrentContributionData()
    } verify { (withoutFile, withFile) ->
        val defaultContribution = parseContribution(withoutFile.data)
        defaultContribution
            ?.let { Triple(it.semver, it.storyIds, it.ease) }
            .assertIsEqualTo(Triple("Minor", listOf("TICKET-75"), 3))
        parseContribution(withFile.data)
            .assertIsEqualTo(defaultContribution)
    }

    @Test
    fun sharedRevertCancelsOnlyTheVersionSignalKeepingAllCredit() = longAsyncSetup(object {
        lateinit var first: CommitRef
        lateinit var last: CommitRef
    }) {
        setupWithDefaults()
        val git = initializeGitRepo(listOf("initial"))
        git.newAnnotatedTag("1.2.3", "HEAD", "Ada", "ada@example.org")
        first = git.addCommitWithMessage("[minor] add API [T-1] -1-")
        git.commit("[major] remove API [T-2] -5-", "Ada", "ada@example.org", "Ada", "ada@example.org")
        val target = git.headCommitId()
        git.commit("[none] restore API [T-3] -2-\n\nUndo: $target", "Bob", "bob@example.org", "Bob", "bob@example.org")
        last = git.show("HEAD") ?: error("Missing revert")
        writeConventionFile(".zgt", """{"revertRegex":"^Undo: (?<commitId>.+)$"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        val credit = parseContribution(result.data)
        credit?.semver.assertIsEqualTo("Minor")
        credit?.authors.assertIsEqualTo(listOf("ada@example.org", "bob@example.org") + defaultAuthors)
        credit?.storyIds.assertIsEqualTo(listOf("T-1", "T-2", "T-3"))
        credit?.commitCount.assertIsEqualTo(3)
        credit?.firstCommit.assertIsEqualTo(first.id)
        credit?.lastCommit.assertIsEqualTo(last.id)
        credit?.ease.assertIsEqualTo(5)
    }

    @Test
    fun sharedFileConfiguresCommitConventions() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login"))
        writeConventionFile(".ze-great-tools", """{"minorRegex":"feat:","releaseBranch":"main"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun sharedConventionalConfigRecognizesBreakingFooterAndKeepsMetadata() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(
            commits = listOf(
                "fix(api): remove legacy endpoint\n\nUpdate callers [TICKET-85].\n\n" +
                    "Co-authored-by: Example <example@example.com>\nBREAKING-CHANGE: update clients",
            ),
        )
        writeConventionFile(".ze-great-tools", conventionalCommitConfig)
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        val contribution = parseContribution(result.data)
        contribution?.semver.assertIsEqualTo("Major")
        contribution?.storyIds.assertIsEqualTo(listOf("TICKET-85"))
        contribution?.authors?.contains("example@example.com").assertIsEqualTo(true)
    }

    @Test
    fun storyIdsFromEveryCommitAreListedInOrderOfFirstAppearance() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("[TICKET-2] [TICKET-1] start", "[TICKET-1] [TICKET-3] follow up"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        Json.parseToJsonElement(result.data).jsonObject["storyIds"]
            ?.jsonArray
            ?.map { it.jsonPrimitive.content }
            .assertIsEqualTo(listOf("TICKET-2", "TICKET-1", "TICKET-3"))
    }

    @Test
    fun defaultSettingsReadSemverAndStoryIdsOnlyFromCommitSubject() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("[patch] improve login [TICKET-79]\n\nA later [major] change will follow [TICKET-80]"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        parseContribution(result.data)
            ?.let { it.semver to it.storyIds }
            .assertIsEqualTo("Patch" to listOf("TICKET-79"))
    }

    @Test
    fun patternStartingWithSlashIsAnOrdinaryRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(minorRegex = "/api/")
        initializeGitRepo(commits = listOf("improve api docs", "[patch] fix login"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Patch")
    }

    @Test
    fun versionRegexAloneDecidesSemver() = longAsyncSetup(object {}) {
        setupWithOverrides(versionRegex = UNIFIED_REGEX)
        initializeGitRepo(commits = listOf("[major] improve MID-tier login"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun sharedFileVersionRegexDecidesSemver() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("[major] improve MID-tier login"))
        writeConventionFile(".zgt", """{"versionRegex":"$UNIFIED_REGEX"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun taggerFileVersionRegexDecidesSemver() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("[major] improve MID-tier login"))
        writeConventionFile(".tagger", """{"versionRegex":"$UNIFIED_REGEX"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun sharedFilePatternsIgnoreCase() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("FEAT: improve login"))
        writeConventionFile(".zgt", """{"minorRegex":"feat:"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun replacedRegexIgnoresCase() = longAsyncSetup(object {}) {
        setupWithOverrides(minorRegex = "feat:")
        initializeGitRepo(commits = listOf("FEAT: improve login"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun inlineFlagMakesReplacedRegexCaseSensitive() = longAsyncSetup(object {}) {
        setupWithOverrides(minorRegex = "(?-i:feat):")
        initializeGitRepo(commits = listOf("FEAT: shout about login", "[patch] fix login"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Patch")
    }

    @Test
    fun zegreattoolsFileIsASharedFile() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login"))
        writeConventionFile(".zegreattools", """{"minorRegex":"feat:"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun zgtFileIsASharedFile() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login"))
        writeConventionFile(".zgt", """{"minorRegex":"feat:"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun sharedFileConfiguresDiggerOnlySettings() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("improve login TICKET-75"))
        writeConventionFile(".zgt", """{"storyIdRegex":"(?<storyId>TICKET-[0-9]+)","releaseBranch":"main"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        parseContribution(result.data)
            ?.storyIds
            .assertIsEqualTo(listOf("TICKET-75"))
    }

    @Test
    fun taggerFileConfiguresCommitConventions() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login"))
        writeConventionFile(".tagger", """{"minorRegex":"feat:","releaseBranch":"main"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun explicitRegexOverridesDiggerFile() = longAsyncSetup(object {}) {
        setupWithOverrides(minorRegex = "feat:")
        initializeGitRepo(commits = listOf("feat: improve login"))
        writeConventionFile(".digger", """{"minorRegex":"bug:"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.semver().assertIsEqualTo("Minor")
    }

    @Test
    fun multipleSharedFilesAreRejected() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login"))
        writeConventionFile(".zgt", """{"minorRegex":"feat:"}""")
        writeConventionFile(".ze-great-tools", """{"minorRegex":"bug:"}""")
    } exercise {
        runCurrentContributionDataExpectingFailure()
    } verify { output ->
        output.contains("Found multiple shared convention files (.ze-great-tools, .zgt). Keep only one.")
            .assertIsEqualTo(true, output)
    }

    @Test
    fun storyIdRegexWithoutGroupInFileIsRejected() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("improve login TICKET-75"))
        writeConventionFile(".digger", """{"storyIdRegex":"TICKET-[0-9]+"}""")
    } exercise {
        runCurrentContributionDataExpectingFailure()
    } verify { output ->
        output.contains("StoryIdRegex must include a storyId group. The regex was: TICKET-[0-9]+")
            .assertIsEqualTo(true, output)
    }

    @Test
    fun invalidTagRegexInFileIsRejected() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("improve login"))
        writeConventionFile(".digger", """{"tagRegex":"["}""")
    } exercise {
        runCurrentContributionDataExpectingFailure()
    } verify { output ->
        output.contains("Invalid tagRegex")
            .assertIsEqualTo(true, output)
    }

    @Test
    fun taggerFileDoesNotConfigureDiggerOnlySettings() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("improve login"))
        writeConventionFile(".tagger", """{"storyIdRegex":"(?<storyId>login)"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        parseContribution(result.data)
            ?.storyIds
            .assertIsEqualTo(emptyList())
    }

    @Test
    fun diggerFileConfiguresLabel() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("improve login"))
        writeConventionFile(".digger", """{"label":"from-digger-file"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        parseContribution(result.data)
            ?.label
            .assertIsEqualTo("from-digger-file")
    }

    @Test
    fun invalidDiggerFileIsRejected() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login"))
        writeConventionFile(".digger", "not json")
    } exercise {
        runCurrentContributionDataExpectingFailure()
    } verify { output ->
        output.contains("Failed to parse .digger file:")
            .assertIsEqualTo(true, output)
    }

    fun initializeGitRepo(commits: List<String>) = initializeGitRepo(
        directory = projectDir,
        addFileNames = addFileNames,
        commits = commits,
    )

    @Test
    fun tracingCurrentReportShowsOneDepthProbeAndReturnsTheCommit() = longAsyncSetup(object {}) {
        setupWithOverrides(showCommands = true)
        initializeGitRepo(commits = listOf("commit 1"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.output.contains("ls-remote").assertIsEqualTo(false)
        result.output.lines().count { it == "git rev-parse --is-shallow-repository" }
            .assertIsEqualTo(1, result.output)
        parseContribution(result.data)?.commitCount.assertIsEqualTo(1)
    }

    @Test
    fun withShowCommandsDisabledDoesNotLogGitCommandsToOutput() = longAsyncSetup(object {}) {
        setupWithOverrides(showCommands = false)
        initializeGitRepo(commits = listOf("commit 1"))
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        result.output.contains("checkout is shallow").assertIsEqualTo(false)
        result.output.lines().filter { it.startsWith("git ") }.assertIsEqualTo(emptyList(), result.output)
    }
}
