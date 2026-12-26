package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.tagger.core.TagErrors
import com.zegreatrob.tools.tagger.core.TagWarnings
import com.zegreatrob.tools.test.git.addCommitWithMessage
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.getEnvironmentVariable
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.removeDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface TagTestSpec {
    var projectDir: String
    val addFileNames: Set<String>

    @BeforeTest
    fun setUpProjectDir() {
        projectDir = createTempDirectory()
    }

    @AfterTest
    fun deleteProjectDir() {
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
        getEnvironmentVariable("GIT_CONFIG_COUNT").assertIsEqualTo(
            "0",
            "Git configuration overrides must not supply a test identity",
        )
        getEnvironmentVariable("GIT_CONFIG_PARAMETERS").assertIsEqualTo(
            "",
            "Git command-line configuration must not leak into tests",
        )
    }

    fun initializeGitRepo(
        commits: List<String>,
        initialTag: String? = null,
        remoteUrl: String = projectDir,
    ) = initializeGitRepo(
        directory = projectDir,
        remoteUrl = remoteUrl,
        addFileNames = addFileNames,
        initialTag = initialTag,
        commits = commits,
    )

    fun createOrigin(env: Map<String, String> = emptyMap()): Pair<String, GitAdapter> {
        val directory = createTempDirectory()
        val adapter = GitAdapter(directory, env)
        adapter.init()
        adapter.config("receive.denyCurrentBranch", "ignore")
        adapter.disableGpgSign()
        adapter.addCommitWithMessage("init")
        return directory to adapter
    }

    fun initializeIdentitylessRepo(): GitAdapter {
        val environment = listOf("PATH", "GIT_CONFIG_GLOBAL", "GIT_CONFIG_SYSTEM")
            .associateWith { getEnvironmentVariable(it) ?: "" }
        val (originDirectory) = createOrigin(environment)
        return initializeGitRepo(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
            remoteUrl = originDirectory,
        ).also(GitAdapter::push)
    }

    fun initializeRepoWithUnavailableRemote(
        commits: List<String>,
        initialTag: String? = null,
    ): Pair<GitAdapter, GitAdapter> {
        val (originDirectory, originGitAdapter) = createOrigin()
        val gitAdapter = initializeGitRepo(commits, initialTag, originDirectory)
        gitAdapter.push()
        gitAdapter.config("remote.origin.url", "$originDirectory/unavailable")
        return gitAdapter to originGitAdapter
    }

    fun configureWithDefaults()
    fun configureWithOverrides(
        releaseBranch: String? = null,
        userName: String? = null,
        userEmail: String? = null,
        warningsAsErrors: Boolean? = null,
        allowDetachedHead: Boolean? = null,
        pushScope: String? = null,
        failOnTagConflict: Boolean? = null,
    )

    fun execute(version: String): TestResult

    fun calculate(): TestResult

    /** Adds [message] to the adapter's warning channel, independent of any production warning. */
    fun injectWarning(message: String)

    @Test
    fun warningIsReportedAndTaggingContinuesWhenWarningsAreNotErrors() = setup(object {
        val origin = createTempDirectory()
        val warning = "Synthetic warning for escalation"
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", pushScope = "requested")
        injectWarning(warning)
        runProcess(listOf("git", "init", "--bare"), origin)
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0", origin)
    } exercise {
        execute("1.2.1")
    } verifyAnd { result ->
        val message = result.assertIsOfType<TestResult.Success>().message
        message.contains("WARNING: $warning").assertIsEqualTo(true, message)
        GitAdapter(origin).listAllTagNames().assertIsEqualTo(listOf("1.2.1"))
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun warningFailsBeforeCreatingOrPushingTagWhenWarningsAreErrors() = setup(object {
        val origin = createTempDirectory()
        val warning = "Synthetic warning for escalation"
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(
            releaseBranch = "master",
            userName = "Test",
            userEmail = "test@example.org",
            pushScope = "requested",
            warningsAsErrors = true,
        )
        injectWarning(warning)
        runProcess(listOf("git", "init", "--bare"), origin)
        git = initializeGitRepo(listOf("init", "[patch] change"), "1.2.0", origin)
    } exercise {
        execute("1.2.1")
    } verifyAnd { result ->
        val reason = result.assertIsOfType<TestResult.Failure>().reason
        reason.contains("WARNING: $warning").assertIsEqualTo(true, reason)
        reason.contains("Warnings escalated to errors because warningsAsErrors is enabled: $warning").assertIsEqualTo(true, reason)
        git.listAllTagNames().assertIsEqualTo(listOf("1.2.0"))
        GitAdapter(origin).listAllTagNames().assertIsEqualTo(emptyList())
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun omittedPushScopeWarnsThatOnlyTheRequestedTagWillBePushedNextMajor() = setup(object {
        val origin = createTempDirectory()
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org")
        runProcess(listOf("git", "init", "--bare"), origin)
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0", origin)
    } exercise {
        execute("1.2.1")
    } verifyAnd { result ->
        val message = result.assertIsOfType<TestResult.Success>().message
        message.contains("WARNING: ${TagWarnings.OMITTED_PUSH_SCOPE}").assertIsEqualTo(true, message)
        GitAdapter(origin).listAllTagNames().sorted().assertIsEqualTo(listOf("1.2.0", "1.2.1"))
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun explicitPushScopeAllDoesNotWarnAboutTheUpcomingDefault() = explicitPushScopeDoesNotWarn("all")

    @Test
    fun explicitPushScopeRequestedDoesNotWarnAboutTheUpcomingDefault() = explicitPushScopeDoesNotWarn("requested")

    fun explicitPushScopeDoesNotWarn(pushScope: String) = setup(object {
        val origin = createTempDirectory()
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", pushScope = pushScope)
        injectWarning("Another warning")
        runProcess(listOf("git", "init", "--bare"), origin)
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0", origin)
    } exercise {
        execute("1.2.1")
    } verifyAnd { result ->
        val message = result.assertIsOfType<TestResult.Success>().message
        message.lines().filter { it.startsWith("WARNING: ") }.assertIsEqualTo(listOf("WARNING: Another warning"), message)
        GitAdapter(origin).listAllTagNames().contains("1.2.1").assertIsEqualTo(true)
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun requestedScopeLeavesUnpublishedBaselineLocal() = setup(object {
        val origin = createTempDirectory()
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", pushScope = "requested")
        runProcess(listOf("git", "init", "--bare"), origin)
        git = initializeGitRepo(listOf("init", "[patch] change"), "1.2.0", origin)
    } exercise {
        execute("1.2.1")
    } verifyAnd { result ->
        (result is TestResult.Success).assertIsEqualTo(true, result.toString())
        val receiver = GitAdapter(origin)
        receiver.listAllTagNames().assertIsEqualTo(listOf("1.2.1"))
        receiver.showTag(git.headCommitId())?.name.assertIsEqualTo("1.2.1")
        git.listAllTagNames().sorted().assertIsEqualTo(listOf("1.2.0", "1.2.1"))
    } teardown {
        removeDirectory(origin)
    }

    fun trackingRelease(origin: String): GitAdapter {
        configureWithDefaults()
        """{"releaseBranch":"master","provenance":"required","userName":"Test","userEmail":"test@example.org"}"""
            .writeToFile("$projectDir/.tagger")
        runProcess(listOf("git", "init", "--bare"), origin)
        return initializeGitRepo(
            directory = projectDir,
            remoteUrl = origin,
            addFileNames = addFileNames + ".tagger",
            commits = listOf("init", "[minor] feature"),
            initialTag = "1.2.0",
        )
    }

    @Test
    fun requiredVerificationKeepsFirstCalculationWhenAnotherCommitYieldsSameVersion() = setup(object {
        val origin = createTempDirectory()
        lateinit var git: GitAdapter
    }) {
        git = trackingRelease(origin)
    } exercise {
        val first = calculate()
        val original = git.headCommitId()
        git.addCommitWithMessage("[patch] fix")
        git.push()
        Triple(first, calculate(), original to execute("1.3.0"))
    } verifyAnd { (first, repeated, tag) ->
        first.assertIsOfType<TestResult.Success>().message.contains("1.3.0").assertIsEqualTo(true)
        val (original, result) = tag
        listOf(repeated, result).forEach {
            val reason = it.assertIsOfType<TestResult.Failure>().reason
            reason.contains(original).assertIsEqualTo(true, reason)
            reason.contains(git.headCommitId()).assertIsEqualTo(true, reason)
            reason.contains("1.3.0").assertIsEqualTo(true, reason)
        }
        git.listAllTagNames().assertIsEqualTo(listOf("1.2.0"))
        GitAdapter(origin).listAllTagNames().contains("1.3.0").assertIsEqualTo(false)
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun requiredVerificationRejectsDriftEvenWhenTheNewCommitAlreadyHasTheRequestedTag() = setup(object {
        val origin = createTempDirectory()
        lateinit var git: GitAdapter
    }) {
        git = trackingRelease(origin)
    } exercise {
        val original = git.headCommitId()
        val calculation = calculate()
        git.addCommitWithMessage("[patch] fix")
        git.push()
        git.newAnnotatedTag("1.3.0", "HEAD", "Test", "test@example.org")
        Triple(original, calculation, execute("1.3.0"))
    } verifyAnd { (original, calculation, result) ->
        calculation.assertIsOfType<TestResult.Success>()
        val reason = result.assertIsOfType<TestResult.Failure>().reason
        reason.contains(original).assertIsEqualTo(true, reason)
        reason.contains(git.headCommitId()).assertIsEqualTo(true, reason)
        GitAdapter(origin).listAllTagNames().contains("1.3.0").assertIsEqualTo(false)
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun snapshotVersionIsLeftUntaggedWithoutCheckingAnEarlierReleaseCalculation() = setup(object {
        val origin = createTempDirectory()
        lateinit var git: GitAdapter
    }) {
        git = trackingRelease(origin)
        calculate().assertIsOfType<TestResult.Success>().message.contains("1.3.0").assertIsEqualTo(true)
    } exercise {
        execute("1.3.0-SNAPSHOT")
    } verifyAnd { result ->
        (result as? TestResult.Failure)?.reason.assertIsEqualTo(null)
        git.listAllTagNames().assertIsEqualTo(listOf("1.2.0"))
        GitAdapter(origin).listAllTagNames().assertIsEqualTo(emptyList())
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun requiredVerificationExplainsHowToTransferMissingRecordBeforeTagging() = setup(object {
        val version = "1.0.0"
        lateinit var git: GitAdapter
    }) {
        configureWithDefaults()
        """{"releaseBranch":"master","provenance":"required"}""".writeToFile("$projectDir/.tagger")
        git = initializeGitRepo(listOf("init", "[patch] change"))
    } exercise {
        execute(version)
    } verify { result ->
        val reason = result.assertIsOfType<TestResult.Failure>().reason
        reason.contains("$projectDir/.git/tagger-calculation").assertIsEqualTo(true, reason)
        reason.contains("--provenance-file").assertIsEqualTo(true, reason)
        reason.contains("same build").assertIsEqualTo(true, reason)
        git.listAllTagNames().assertIsEqualTo(emptyList())
    }

    @Test
    fun sharedFileConfiguresTagSettings() = setup(object {
        val expectedVersion = "1.0.0"
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides()
        val (originDirectory) = createOrigin()
        gitAdapter = initializeGitRepo(listOf("init", "[patch] commit 1"), remoteUrl = originDirectory)
        gitAdapter.push()
        """{"releaseBranch":"master","userName":"RoB as Test","userEmail":"test@zegreatrob.com","storyIdRegex":"(?<storyId>.*)"}"""
            .writeToFile("$projectDir/.zgt")
    } exercise {
        execute(expectedVersion)
    } verify { result ->
        result.assertIsOfType<TestResult.Success>()
        gitAdapter.showTag("HEAD")?.name.assertIsEqualTo(expectedVersion)
    }

    @Test
    fun whenUserNameAndEmailAreConfiguredTagWillTagAndPush() = setup(object {
        val expectedVersion = "1.0.0"
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithDefaults()

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")
        gitAdapter = initializeGitRepo(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
            remoteUrl = originDirectory,
        )
        gitAdapter.push()

        runProcess(listOf("git", "config", "user.email", "test@zegreatrob.com"), projectDir)
        runProcess(listOf("git", "config", "user.name", "RoB as Test"), projectDir)
    } exercise {
        execute(expectedVersion)
    } verify { result ->
        result.assertIsOfType<TestResult.Success>()
        gitAdapter.showTag("HEAD")?.name.assertIsEqualTo(expectedVersion)
    }

    fun GitAdapter.disableGpgSign() {
        config("commit.gpgsign", "false")
    }

    @Test
    fun whenUserNameAndEmailAreParametersTagWillTagAndPush() = setup(object {
        val expectedVersion = "1.0.0"
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(
            releaseBranch = "master",
            userName = "RoB as Test",
            userEmail = "test@zegreatrob.com",
            warningsAsErrors = true,
            pushScope = "all",
        )

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")
        gitAdapter = initializeGitRepo(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
            remoteUrl = originDirectory,
        )
        gitAdapter.push()
    } exercise {
        execute(expectedVersion)
    } verify { result ->
        result.assertIsOfType<TestResult.Success>()
        gitAdapter.showTag("HEAD")?.name.assertIsEqualTo(expectedVersion)
    }

    @Test
    fun tagWillFailWhenUserEmailAndNameAreNotConfigured() = setup(object {
        val version = "1.0.0"
        val expectedError = "Committer identity unknown"
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", warningsAsErrors = true, pushScope = "all")

        gitAdapter = initializeIdentitylessRepo()
    } exercise {
        execute(version)
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().run {
            reason.contains(expectedError).assertIsEqualTo(
                true,
                "Expected error to include: $expectedError\nActual:\n$reason",
            )
        }
        gitAdapter.showTag("HEAD")?.name.assertIsNotEqualTo(version)
    }

    @Test
    fun tagWillFailWhenUserEmailAndNameAreNotConfiguredAndWarningsAreNotErrors() = setup(object {
        val version = "1.0.0"
        val expectedError = "Committer identity unknown"
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", warningsAsErrors = false)

        gitAdapter = initializeIdentitylessRepo()
    } exercise {
        execute(version)
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().run {
            reason.contains(expectedError).assertIsEqualTo(
                true,
                "Expected error to include: $expectedError\nActual:\n$reason",
            )
        }
        gitAdapter.showTag("HEAD")?.name.assertIsNotEqualTo(version)
    }

    @Test
    fun whenNotOnCorrectBranchAndWarningsAsErrorsTagWillNotDoAnythingAndError() = setup(object {
        val version = "1.0.0"
        val expectedError = TagErrors.wrapper(TagErrors.skipMessageNotOnReleaseBranch("trunk", "master"))
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "trunk", warningsAsErrors = true, pushScope = "all")

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")
        gitAdapter = initializeGitRepo(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
            remoteUrl = originDirectory,
        )
        gitAdapter.push()

        runProcess(listOf("git", "config", "user.email", "test@zegreatrob.com"), projectDir)
        runProcess(listOf("git", "config", "user.name", "RoB as Test"), projectDir)
    } exercise {
        execute(version)
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().run {
            reason.contains(expectedError).assertIsEqualTo(
                true,
                "Expected error to include: $expectedError\nActual:\n$reason",
            )
        }
        gitAdapter.showTag("HEAD")?.name.assertIsNotEqualTo(version)
    }

    @Test
    fun whenNotOnCorrectBranchTagWillNotDoAnythingAndError() = setup(object {
        val version = "1.0.0"
        val expectedMessage = TagErrors.wrapper(TagErrors.skipMessageNotOnReleaseBranch("trunk", "master"))
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "trunk", warningsAsErrors = false)

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")
        gitAdapter = initializeGitRepo(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
            remoteUrl = originDirectory,
        )
        gitAdapter.push()

        runProcess(listOf("git", "config", "user.email", "test@zegreatrob.com"), projectDir)
        runProcess(listOf("git", "config", "user.name", "RoB as Test"), projectDir)
    } exercise {
        execute(version)
    } verify { result ->
        result.assertIsOfType<TestResult.Success>().run {
            message.contains(expectedMessage).assertIsEqualTo(
                true,
                "Expected message to include: $expectedMessage\nActual:\n$message",
            )
        }
        gitAdapter.showTag("HEAD")?.name.assertIsNotEqualTo(version)
    }

    @Test
    fun whenAllowDetachedHeadTrueButNotDetachedAndNotOnReleaseBranchWillError() = setup(object {
        val version = "1.0.0"
        val expectedError = TagErrors.wrapper(TagErrors.skipMessageNotOnReleaseBranch("trunk", "master"))
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(
            releaseBranch = "trunk",
            warningsAsErrors = true,
            pushScope = "all",
            allowDetachedHead = true,
        )

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")
        gitAdapter = initializeGitRepo(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
            remoteUrl = originDirectory,
        )
        gitAdapter.push()

        runProcess(listOf("git", "config", "user.email", "test@zegreatrob.com"), projectDir)
        runProcess(listOf("git", "config", "user.name", "RoB as Test"), projectDir)
    } exercise {
        execute(version)
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().run {
            reason.contains(expectedError).assertIsEqualTo(
                true,
                "Expected error to include: $expectedError\nActual:\n$reason",
            )
        }
        gitAdapter.showTag("HEAD")?.name.assertIsNotEqualTo(version)
    }

    @Test
    fun allowDetachedHeadPermitsTaggingDetachedHead() = setup(object {
        val commits = listOf("init", "[patch] commit 1")
        val initialTag = "1.2.3"
        val expectedVersion = "1.2.4"
    }) {
        configureWithOverrides(
            releaseBranch = "master",
            allowDetachedHead = true,
        )

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")

        val gitAdapter = initializeGitRepo(
            commits = commits,
            initialTag = initialTag,
            remoteUrl = originDirectory,
        )
        gitAdapter.push()

        runProcess(listOf("git", "checkout", "--detach"), projectDir)
        runProcess(listOf("git", "config", "user.email", "test@zegreatrob.com"), projectDir)
        runProcess(listOf("git", "config", "user.name", "RoB as Test"), projectDir)
    } exercise {
        execute(expectedVersion)
    } verify { result ->
        result.assertIsOfType<TestResult.Success>()

        val gitAdapter = GitAdapter(projectDir)
        gitAdapter.showTag("HEAD")
            ?.name
            .assertIsEqualTo(expectedVersion)
    }

    @Test
    fun failOnTagConflictRejectsAnotherTagOnHeadEvenWhenWarningsAreAllowed() = setup(object {
        val origin = createTempDirectory()
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(
            releaseBranch = "master",
            userName = "Test",
            userEmail = "test@example.org",
            warningsAsErrors = false,
            pushScope = "requested",
            failOnTagConflict = true,
        )
        runProcess(listOf("git", "init", "--bare"), origin)
        git = initializeGitRepo(listOf("init"), initialTag = "1.0.3", remoteUrl = origin)
        git.pushTags()
    } exercise {
        execute("1.0.9")
    } verifyAnd { result ->
        val reason = result.assertIsOfType<TestResult.Failure>().reason
        reason.lineSequence().any { "1.0.3" in it && "1.0.9" in it }.assertIsEqualTo(true, reason)
        git.listAllTagNames().assertIsEqualTo(listOf("1.0.3"))
        GitAdapter(origin).listAllTagNames().assertIsEqualTo(listOf("1.0.3"))
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun whenTagAlreadyExistsOnCurrentCommitTagWillSucceedIdempotently() = setup(object {
        val expectedVersion = "1.0.0"
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", warningsAsErrors = false)

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")
        gitAdapter = initializeGitRepo(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
            remoteUrl = originDirectory,
        )
        gitAdapter.push()

        runProcess(listOf("git", "config", "user.email", "test@zegreatrob.com"), projectDir)
        runProcess(listOf("git", "config", "user.name", "RoB as Test"), projectDir)

        val firstResult = execute(expectedVersion)
        firstResult.assertIsOfType<TestResult.Success>()
    } exercise {
        execute(expectedVersion)
    } verify { result ->
        result.assertIsOfType<TestResult.Success>().run {
            message.contains(TagErrors.alreadyTagged(expectedVersion))
                .assertIsEqualTo(false, "Expected no warning when tag exists on same commit for idempotency")
        }
        gitAdapter.showTag("HEAD")?.name.assertIsEqualTo(expectedVersion)
    }

    @Test
    fun tagWillFailWhenTagsCannotBePushedAndWarningsAreNotErrors() = setup(object {
        val version = "1.0.0"
        val expectedError = "Command failed: git push --tags"
        lateinit var gitAdapter: GitAdapter
        lateinit var originGitAdapter: GitAdapter
    }) {
        configureWithOverrides(
            releaseBranch = "master",
            userName = "RoB as Test",
            userEmail = "test@zegreatrob.com",
            warningsAsErrors = false,
        )

        val adapters = initializeRepoWithUnavailableRemote(
            listOf("init", "[patch] commit 1", "[patch] commit 2"),
        )
        gitAdapter = adapters.first
        originGitAdapter = adapters.second
    } exercise {
        execute(version)
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().run {
            reason.contains(expectedError).assertIsEqualTo(
                true,
                "Expected error to include: $expectedError\nActual:\n$reason",
            )
        }
        gitAdapter.showTag("HEAD")?.name.assertIsEqualTo(version)
        originGitAdapter.listAllTagNames().contains(version).assertIsEqualTo(false)
    }

    @Test
    fun whenTagExistsOnDifferentCommitTagWillFailWithError() = setup(object {
        val version = "1.0.0"
        lateinit var gitAdapter: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", warningsAsErrors = true, pushScope = "all")

        val originDirectory = createTempDirectory()
        val originGitAdapter = GitAdapter(originDirectory)
        originGitAdapter.init()
        originGitAdapter.config("receive.denyCurrentBranch", "ignore")
        originGitAdapter.disableGpgSign()
        originGitAdapter.addCommitWithMessage("init")
        gitAdapter = initializeGitRepo(
            listOf("init", "[patch] commit 1"),
            remoteUrl = originDirectory,
        )
        gitAdapter.push()

        runProcess(listOf("git", "config", "user.email", "test@zegreatrob.com"), projectDir)
        runProcess(listOf("git", "config", "user.name", "RoB as Test"), projectDir)

        execute(version)

        gitAdapter.addCommitWithMessage("[patch] commit 2")
    } exercise {
        execute(version)
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().run {
            reason.contains("already exists").assertIsEqualTo(
                true,
                "Expected error to mention tag already exists\nActual:\n$reason",
            )
        }
    }
}
