package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.async.asyncSetup
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.TagRef
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.json.ContributionParser.parseContributions
import com.zegreatrob.tools.digger.model.Contribution
import com.zegreatrob.tools.test.git.addCommitWithMessage
import com.zegreatrob.tools.test.git.addTag
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.defaultAuthors
import com.zegreatrob.tools.test.git.ffOnlyInBranch
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.mergeInBranch
import com.zegreatrob.tools.test.git.removeDirectory
import com.zegreatrob.tools.test.git.switchToNewBranch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface AllContributionTestSpec : SetupWithOverrides {
    data class AllContributionDataResult(
        val output: String,
        val data: String,
    )

    var projectDir: String
    val addFileNames: Set<String>

    fun setupWithDefaults()
    fun runAllContributionData(): AllContributionDataResult
    fun runAllContributionDataExpectingFailure(): String
    fun runRelease(vararg options: String): String
    fun verifyOutput(result: AllContributionDataResult) = Unit
    private fun <C : Any> longAsyncSetup(
        context: C,
        additionalActions: suspend C.() -> Unit = {},
    ) = asyncSetup(
        context,
        timeoutMs = 360_000,
        additionalActions = additionalActions,
    )
    fun initializeGitRepo(commits: List<String>) = initializeGitRepo(
        directory = projectDir,
        addFileNames = addFileNames,
        commits = commits,
    )

    @BeforeTest
    fun setupProjectDir() {
        projectDir = createTempDirectory()
    }

    @AfterTest
    fun tearDown() {
        removeDirectory(projectDir)
    }

    @Test
    fun clonedLightweightV1DividesCreditsUnlessAnnotatedOnlyEvenWithVerification() = longAsyncSetup(object {
        val root = createTempDirectory()
        val bob = ReleaseCredit("v2", listOf("bob@example.org"), listOf("TOOL-2"), hasTagDate = true)
        val ada = ReleaseCredit("v1", listOf("ada@example.org"), listOf("TOOL-1"), hasTagDate = false)
        val both = ReleaseCredit("v2", listOf("ada@example.org", "bob@example.org"), listOf("TOOL-1", "TOOL-2"), hasTagDate = true)
    }) {
        cloneReleases(root, projectDir, lightweight = true)
    } exercise {
        fun reports() = localAndVerifiedReports(projectDir) { parseContributions(runAllContributionData().data) }
        val lightweight = reports()
        replaceLightweightV1WithAnnotationAtSameCommit(projectDir)
        lightweight to reports()
    } verifyAnd { (lightweight, annotated) ->
        val split = listOf(bob, ada)
        val control = listOf(bob, ada.copy(hasTagDate = true))
        lightweight.assertBoth(
            ReleaseReports(defaults = split, explicitFalseOverTrue = split, explicitTrueOverFalse = listOf(both)),
        )
        annotated.assertBoth(
            ReleaseReports(defaults = control, explicitFalseOverTrue = control, explicitTrueOverFalse = control),
        )
    } teardown {
        removeDirectory(root)
    }

    @Test
    fun missingReleaseBlocksAllUntilRestoringOnlyV1() = longAsyncSetup(object {
        val origin = createTempDirectory()
    }) {
        setupWithDefaults()
        publishReleasesAndRemoveLocalV1(origin, projectDir)
    } exercise {
        val failure = runAllContributionDataExpectingFailure()
        restoreV1(projectDir)
        failure to runAllContributionData()
    } verifyAnd { (failure, restored) ->
        failure.contains("missing locally: v1").assertIsEqualTo(true, failure)
        parseContributions(restored.data)
            .map { Triple(it.tagName, it.authors, it.storyIds) }
            .assertIsEqualTo(
                listOf(
                    Triple("v2", listOf("bob@example.org"), listOf("TOOL-2")),
                    Triple("v1", listOf("ada@example.org"), listOf("TOOL-1")),
                ),
            )
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun omittedFreshTagsSettingWarnsOnceThatVerificationWillBecomeTheDefault() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(directory = projectDir, addFileNames = addFileNames, commits = listOf("first"))
    } exercise {
        runAllContributionData()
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
        runAllContributionData()
    } verify { result ->
        result.output.freshTagsDefaultChangeWarnings().assertIsEqualTo(0, result.output)
    }

    @Test
    fun freshTagsSetInTheAdapterDoesNotWarnOfTheDefaultChange() = longAsyncSetup(object {}) {
        setupWithOverrides(requireFreshTags = false)
        initializeLocalHistory("first")
    } exercise {
        runAllContributionData()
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
        val shallow = runAllContributionData()
        fetchFullHistoryAndTags(projectDir)
        shallow to runAllContributionData()
    } verifyAnd { (shallow, restored) ->
        verifyReleaseRecovery(
            parseContributions(shallow.data).firstOrNull(),
            parseContributions(restored.data).firstOrNull(),
            shallow.output,
            restored.output,
        )
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun replaysCancellationAndWarnsWhenALaterRevertTargetsARelease() = longAsyncSetup(object {
        lateinit var feature: CommitRef
    }) {
        setupWithDefaults()
        val git = initializeGitRepo(listOf("initial"))
        git.newAnnotatedTag("1.2.3", "HEAD", "Ada", "ada@example.org")
        feature = git.addCommitWithMessage("[minor] add API")
        val breaking = git.addCommitWithMessage("[major] remove API")
        git.addCommitWithMessage("[none] restore API\n\nUndo: ${breaking.id}")
        git.newAnnotatedTag("1.3.0", "HEAD", "Ada", "ada@example.org")
        git.addCommitWithMessage("Revert \"[minor] add API\"\n\nUndo: ${feature.id}")
        """{"revertRegex":"^Undo: (?<commitId>.+)$"}""".writeToFile("$projectDir/.zgt")
    } exercise {
        runAllContributionData()
    } verify { result ->
        parseContributions(result.data)
            .map { Triple(it.tagName, it.semver, it.commitCount) }
            .assertIsEqualTo(listOf(Triple(null, "Minor", 1), Triple("1.3.0", "Minor", 3), Triple("1.2.3", null, 1)))
        result.output.contains("${feature.id} is outside this window").assertIsEqualTo(true, result.output)
    }

    @Test
    fun diggerFileConfiguresAllContributions() = longAsyncSetup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login TICKET-75"))
        """{"minorRegex":"feat:","storyIdRegex":"(?<storyId>TICKET-[0-9]+)"}""".writeToFile("$projectDir/.digger")
    } exercise {
        runAllContributionData()
    } verify { result ->
        parseContributions(result.data)
            .map { it.semver to it.storyIds }
            .assertIsEqualTo(listOf("Minor" to listOf("TICKET-75")))
    }

    @Test
    fun earlierReleaseIncludesOnlyItsOwnStoriesAndBoundaries() = longAsyncSetup(object {
        lateinit var lower: TagRef
        lateinit var upper: TagRef
    }) {
        setupWithDefaults()
        val git = initializeGitRepo(listOf("first [TOOL-1]"))
        git.config("user.name", "Test")
        git.config("user.email", "test@example.org")
        lower = git.addTag("v1")
        git.addCommitWithMessage("second [TOOL-2] [TOOL-3]")
        upper = git.addTag("v2")
        git.addCommitWithMessage("pending [TOOL-3] [TOOL-4]")
        """{"requireFreshTags":false,"releaseTag":"v1","releaseOnly":"authors"}""".writeToFile("$projectDir/.digger")
    } exercise {
        runRelease("--tag=v2", "--only=stories")
    } verify { output ->
        val report = Json.parseToJsonElement(output).jsonObject
        report.keys.assertIsEqualTo(setOf("tagName", "lastCommit", "previousTagName", "previousTagCommit", "storyIds"))
        report["storyIds"]?.jsonArray?.map { it.jsonPrimitive.content }.assertIsEqualTo(listOf("TOOL-2", "TOOL-3"))
        report["tagName"]?.jsonPrimitive?.content.assertIsEqualTo(upper.name)
        report["lastCommit"]?.jsonPrimitive?.content.assertIsEqualTo(upper.commitId)
        report["previousTagName"]?.jsonPrimitive?.content.assertIsEqualTo(lower.name)
        report["previousTagCommit"]?.jsonPrimitive?.content.assertIsEqualTo(lower.commitId)
    }

    @Test
    fun willIncludeAllTagSegments() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(
            listOf(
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

        firstCommit = gitAdapter.show("HEAD")!!

        firstRelease = gitAdapter.addTag("release")
        secondCommit =
            gitAdapter.addCommitWithMessage(
                """here's a message
                |
                |
                |Co-authored-by: Third Guy <third@guy.edu>
                |Co-authored-by: 4th Gui <fourth@gui.io>
                """.trimMargin(),
            )
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = firstRelease,
                    lastCommit = secondCommit,
                    expectedAuthors = listOf(
                        "fourth@gui.io",
                        "funk@test.io",
                        "test@funk.edu",
                        "third@guy.edu",
                    ),
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = listOf(
                        "first@guy.edu",
                        "funk@test.io",
                        "second@gui.io",
                        "test@funk.edu",
                    ),
                ),
            ),
        )
    }

    @Test
    fun willExcludeTheTaggedBranchCommitFromTheNewestMergeWindow() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
        lateinit var midRelease: TagRef
        lateinit var thirdCommit: CommitRef
        lateinit var mergeCommit: CommitRef
        lateinit var release2: TagRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("here's a message"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        val writes = GitWriteClock(projectDir, firstCommit.dateTime)
        firstRelease = writes.next().addTag("release1")
        gitAdapter.switchToNewBranch("branch")

        secondCommit = writes.next().addCommitWithMessage("second")
        midRelease = writes.next().addTag("release1-5")
        gitAdapter.checkout("master")

        thirdCommit = writes.next().addCommitWithMessage("third")

        mergeCommit = writes.next().mergeInBranch("branch", "merge")
        release2 = writes.next().addTag("release-2")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = midRelease,
                    firstCommit = thirdCommit,
                    lastCommit = mergeCommit,
                    expectedCommitCount = 2,
                    tag = release2,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    previousTag = firstRelease,
                    firstCommit = secondCommit,
                    lastCommit = secondCommit,
                    expectedCommitCount = 1,
                    tag = midRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = defaultAuthors,
                ),
            ),
        )
    }

    @Test
    fun willCountBothMergesWhenMainIsMergedIntoABranchAndBack() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
        lateinit var mergeToMainCommit: CommitRef
        lateinit var release2: TagRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("here's a message"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        val writes = GitWriteClock(projectDir, firstCommit.dateTime)
        firstRelease = writes.next().addTag("release")

        gitAdapter.switchToNewBranch("branch")
        secondCommit = writes.next().addCommitWithMessage("second")

        gitAdapter.checkout("master")
        writes.next().addCommitWithMessage("third")

        gitAdapter.checkout("branch")
        writes.next().addCommitWithMessage("fourth")
        writes.next().mergeInBranch("master", "merge-to-branch")

        gitAdapter.checkout("master")

        mergeToMainCommit = writes.next().mergeInBranch("branch", "merge-to-main")
        release2 = writes.next().addTag("release-2")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = firstRelease,
                    firstCommit = secondCommit,
                    lastCommit = mergeToMainCommit,
                    expectedCommitCount = 5,
                    tag = release2,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = defaultAuthors,
                ),
            ),
        )
    }

    @Test
    fun willExcludeTaggedMainCommitAfterFastForwardToMergedBranch() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
        lateinit var thirdCommit: CommitRef
        lateinit var secondRelease: TagRef
        lateinit var mergeInBranchCommit: CommitRef
        lateinit var thirdRelease: TagRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("here's a message"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        val writes = GitWriteClock(projectDir, firstCommit.dateTime)
        firstRelease = writes.next().addTag("release-1")

        gitAdapter.switchToNewBranch("branch")
        secondCommit = writes.next().addCommitWithMessage("second")

        gitAdapter.checkout("master")
        thirdCommit = writes.next().addCommitWithMessage("third")
        secondRelease = writes.next().addTag("release-2")

        gitAdapter.checkout("branch")
        writes.next().addCommitWithMessage("fourth")
        mergeInBranchCommit = writes.next().mergeInBranch("master", "merge-to-branch")

        gitAdapter.checkout("master")

        gitAdapter.ffOnlyInBranch("branch")
        thirdRelease = writes.next().addTag("release-3")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = secondRelease,
                    firstCommit = secondCommit,
                    lastCommit = mergeInBranchCommit,
                    expectedCommitCount = 3,
                    tag = thirdRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    previousTag = firstRelease,
                    firstCommit = thirdCommit,
                    lastCommit = thirdCommit,
                    expectedCommitCount = 1,
                    tag = secondRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = defaultAuthors,
                ),
            ),
        )
    }

    @Test
    fun willIncludeBranchCommitsSinceThePreviousMainRelease() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
        lateinit var thirdCommit: CommitRef
        lateinit var secondRelease: TagRef
        lateinit var mergeCommit: CommitRef
        lateinit var thirdRelease: TagRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("first"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        val writes = GitWriteClock(projectDir, firstCommit.dateTime)

        firstRelease = writes.next().addTag("release")
        gitAdapter.switchToNewBranch("branch1")
        secondCommit = writes.next().addCommitWithMessage("second")

        gitAdapter.checkout("master")
        thirdCommit = writes.next().addCommitWithMessage("third")

        secondRelease = writes.next().addTag("release2")
        gitAdapter.checkout("branch1")
        writes.next().addCommitWithMessage("fourth")
        gitAdapter.checkout("master")
        mergeCommit = writes.next().mergeInBranch("branch1", "merge")
        thirdRelease = writes.next().addTag("release3")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = secondRelease,
                    lastCommit = mergeCommit,
                    firstCommit = secondCommit,
                    expectedCommitCount = 3,
                    tag = thirdRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    previousTag = firstRelease,
                    lastCommit = thirdCommit,
                    tag = secondRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = defaultAuthors,
                ),
            ),
        )
    }

    @Test
    fun willIgnoreTagsThatDoNotMatchTagRegex() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
        lateinit var mergeCommit: CommitRef
        lateinit var thirdRelease: TagRef
    }) {
        setupWithOverrides(
            tagRegex = "v(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(?:-((?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\\.(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?",
        )
        val gitAdapter = initializeGitRepo(listOf("first"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        val writes = GitWriteClock(projectDir, firstCommit.dateTime)

        firstRelease = writes.next().addTag("v1.2.8")
        gitAdapter.switchToNewBranch("branch1")
        secondCommit = writes.next().addCommitWithMessage("second")

        gitAdapter.checkout("master")
        writes.next().addCommitWithMessage("third")

        writes.next().addTag("unrelated-tag")
        gitAdapter.checkout("branch1")
        writes.next().addCommitWithMessage("fourth")
        gitAdapter.checkout("master")
        mergeCommit = writes.next().mergeInBranch("branch1", "merge")
        thirdRelease = writes.next().addTag("v20.176.37")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = firstRelease,
                    lastCommit = mergeCommit,
                    firstCommit = secondCommit,
                    expectedCommitCount = 4,
                    tag = thirdRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = defaultAuthors,
                ),
            ),
        )
    }

    @Test
    fun willCountBothMergesAndAllFiveCommitsAcrossNestedBranches() = longAsyncSetup(object {
        lateinit var commitIds: List<String>
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
        lateinit var merge2Commit: CommitRef
        lateinit var thirdRelease: TagRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("first"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        val writes = GitWriteClock(projectDir, firstCommit.dateTime)

        firstRelease = writes.next().addTag("release")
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
        thirdRelease = writes.next().addTag("release3")
        commitIds = runProcess(listOf("git", "rev-list", "release..release3"), projectDir).trim().lines()
        """{"includeCommitIds":true}""".writeToFile("$projectDir/.digger")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = firstRelease,
                    lastCommit = merge2Commit,
                    firstCommit = secondCommit,
                    expectedCommitCount = 7,
                    tag = thirdRelease,
                    expectedAuthors = defaultAuthors,
                ).copy(commitIds = commitIds),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = defaultAuthors,
                ).copy(commitIds = listOf(firstCommit.id)),
            ),
        )
    }

    @Test
    fun whenMergingMultipleTimesFromSameBranchCommitsAreOnlyCountedOnce() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var firstRelease: TagRef
        lateinit var secondCommit: CommitRef
        lateinit var merge1Commit: CommitRef
        lateinit var secondRelease: TagRef
        lateinit var fourthCommit: CommitRef
        lateinit var merge2Commit: CommitRef
        lateinit var thirdRelease: TagRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("first"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        val writes = GitWriteClock(projectDir, firstCommit.dateTime)
        firstRelease = writes.next().addTag("release")

        gitAdapter.switchToNewBranch("branch1")
        secondCommit = writes.next().addCommitWithMessage("second")

        gitAdapter.checkout("master")
        writes.next().addCommitWithMessage("third")
        merge1Commit = writes.next().mergeInBranch("branch1", "merge1")
        secondRelease = writes.next().addTag("release2")

        gitAdapter.checkout("branch1")
        fourthCommit = writes.next().addCommitWithMessage("fourth")
        gitAdapter.checkout("master")
        merge2Commit = writes.next().mergeInBranch("branch1", "merge2")
        thirdRelease = writes.next().addTag("release3")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = secondRelease,
                    lastCommit = merge2Commit,
                    firstCommit = fourthCommit,
                    expectedCommitCount = 2,
                    tag = thirdRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    previousTag = firstRelease,
                    lastCommit = merge1Commit,
                    firstCommit = secondCommit,
                    expectedCommitCount = 3,
                    tag = secondRelease,
                    expectedAuthors = defaultAuthors,
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = firstRelease,
                    expectedAuthors = defaultAuthors,
                ),
            ),
        )
    }

    @Test
    fun willIncludeEaseOfChange() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var tag: TagRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(
            directory = projectDir,
            addFileNames = addFileNames,
            commits = listOf(
                "here's a message -4- more stuff",
            ),
        )
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!

        tag = gitAdapter.addTag("release")
        secondCommit =
            gitAdapter.addCommitWithMessage(
                "-3- here's a message",
            )
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = tag,
                    lastCommit = secondCommit,
                    expectedAuthors = defaultAuthors,
                    expectedEase = 3,
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = tag,
                    expectedAuthors = defaultAuthors,
                    expectedEase = 4,
                ),
            ),
        )
    }

    @Test
    fun willIncludeStoryIds() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var tag: TagRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(commits = listOf("[DOGCOW-17] here's a message"))
        gitAdapter.config("user.name", "Test")
        gitAdapter.config("user.email", "Test")

        firstCommit = gitAdapter.show("HEAD")!!
        tag = gitAdapter.addTag("release")
        secondCommit = gitAdapter.addCommitWithMessage("[DOGCOW-18] -3- here's a message")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    previousTag = tag,
                    lastCommit = secondCommit,
                    expectedAuthors = defaultAuthors,
                    expectedEase = 3,
                    expectedStoryIds = listOf("DOGCOW-18"),
                ),
                toContribution(
                    lastCommit = firstCommit,
                    tag = tag,
                    expectedAuthors = defaultAuthors,
                    expectedStoryIds = listOf("DOGCOW-17"),
                ),
            ),
        )
    }

    @Test
    fun willMergeTheSameStoryIdWithinAContribution() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("[DOGCOW-17] here's a message"))
        firstCommit = gitAdapter.show("HEAD")!!
        secondCommit = gitAdapter.addCommitWithMessage("[DOGCOW-17] -3- here's a message")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    lastCommit = secondCommit,
                    firstCommit = firstCommit,
                    expectedAuthors = defaultAuthors,
                    expectedCommitCount = 2,
                    expectedEase = 3,
                    expectedStoryIds = listOf("DOGCOW-17"),
                ),
            ),
        )
    }

    @Test
    fun willMergeTheDifferentStoryIdsWithinAContribution() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithOverrides(label = "AwesomeProject")
        val gitAdapter = initializeGitRepo(commits = listOf("[DOGCOW-17] here's a message"))
        firstCommit = gitAdapter.show("HEAD")!!
        secondCommit = gitAdapter.addCommitWithMessage("[DOGCOW-18] -3- here's a message")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    lastCommit = secondCommit,
                    firstCommit = firstCommit,
                    expectedAuthors = defaultAuthors,
                    expectedCommitCount = 2,
                    expectedEase = 3,
                    expectedStoryIds = listOf("DOGCOW-17", "DOGCOW-18"),
                    expectedLabel = "AwesomeProject",
                ),
            ),
        )
    }

    @Test
    fun willIncludeFlattenEaseIntoLargestNumber() = longAsyncSetup(object {
        lateinit var firstCommit: CommitRef
        lateinit var secondCommit: CommitRef
    }) {
        setupWithDefaults()
        val gitAdapter = initializeGitRepo(listOf("here's a message -4- more stuff"))
        firstCommit = gitAdapter.show("HEAD")!!
        secondCommit = gitAdapter.addCommitWithMessage("-3- here's a message")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).assertIsEqualTo(
            listOf(
                toContribution(
                    lastCommit = secondCommit,
                    firstCommit = firstCommit,
                    expectedAuthors = defaultAuthors,
                    expectedCommitCount = 2,
                    expectedEase = 4,
                ),
            ),
        )
    }

    @Test
    fun canReplaceMajorRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(majorRegex = ".*(big).*", requireFreshTags = false)

        initializeLocalHistory("[patch] commit 1", "commit (big) 2", "[patch] commit 3")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).map { it.semver }.assertIsEqualTo(listOf("Major"))
    }

    @Test
    fun canReplaceMinorRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(minorRegex = ".*mid.*", requireFreshTags = false)

        initializeLocalHistory("[patch] commit 1", "commit (middle) 2", "[patch] commit 3")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).map { it.semver }.assertIsEqualTo(listOf("Minor"))
    }

    @Test
    fun canReplacePatchRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(patchRegex = ".*tiny.*", requireFreshTags = false)

        initializeLocalHistory("commit 1", "commit (tiny) 2", "commit 3")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).map { it.semver }.assertIsEqualTo(listOf("Patch"))
    }

    @Test
    fun canReplaceNoneRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(noneRegex = ".*(no).*", requireFreshTags = false)

        initializeLocalHistory("commit (no) 1")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        parseAll(result.data).map { it.semver }.assertIsEqualTo(listOf("None"))
    }

    @Test
    fun canReplaceStoryRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(storyRegex = ".*-(?<storyId>.*-.*)-.*", requireFreshTags = false)

        initializeLocalHistory("commit -CowDog-99- 1")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        val contributions = parseAll(result.data)
        contributions.map { it.storyIds }.assertIsEqualTo(listOf(listOf("CowDog-99")))
    }

    @Test
    fun canReplaceEaseRegex() = longAsyncSetup(object {}) {
        setupWithOverrides(easeRegex = """.*\[(?<ease>[0-5])\].*""", requireFreshTags = false)

        initializeLocalHistory("commit [4] 1")
    } exercise {
        runAllContributionData()
    } verify { result ->
        verifyOutput(result)
        val contributions = parseAll(result.data)
        contributions.map { it.ease }.assertIsEqualTo(listOf(4))
    }

    @Test
    fun linearHistoryUsesOneTagListingOneDepthProbeAndOneLog() = longAsyncSetup(object {}) {
        setupWithOverrides(showCommands = true)
        val git = initializeGitRepo(commits = listOf("first", "second"))
        git.config("user.name", "Test")
        git.config("user.email", "Test")
        git.addTag("release")
        git.addCommitWithMessage("third")
    } exercise {
        runAllContributionData()
    } verify { result ->
        result.output.contains("ls-remote").assertIsEqualTo(false)
        parseAll(result.data).map { it.tagName to it.commitCount }
            .assertIsEqualTo(listOf(null to 1, "release" to 2))
        Regex("""git (?:--no-pager )?(tag|rev-parse --is-shallow-repository|log)\b""").findAll(result.output)
            .map { it.groupValues[1] }
            .toList()
            .assertIsEqualTo(listOf("tag", "rev-parse --is-shallow-repository", "log"))
    }

    @Test
    fun withShowCommandsDisabledDoesNotLogGitCommandsToOutput() = longAsyncSetup(object {}) {
        setupWithOverrides(showCommands = false)
        initializeGitRepo(commits = listOf("commit 1"))
    } exercise {
        runAllContributionData()
    } verify { result ->
        result.output.contains("checkout is shallow").assertIsEqualTo(false)
        result.output.lines().filter { it.startsWith("git ") }.assertIsEqualTo(emptyList(), result.output)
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
}
