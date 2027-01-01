package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.tagger.TagTestSpec
import com.zegreatrob.tools.tagger.TestResult
import com.zegreatrob.tools.tagger.assertIsOfType
import com.zegreatrob.tools.tagger.core.TagResult
import com.zegreatrob.tools.tagger.core.TaggerCore
import com.zegreatrob.tools.tagger.core.VersionRegex
import com.zegreatrob.tools.tagger.core.VersionResult
import com.zegreatrob.tools.tagger.core.calculateNextVersion
import com.zegreatrob.tools.tagger.core.tag
import com.zegreatrob.tools.test.git.addCommitWithMessage
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.fail

class TagCommandTest : TagTestSpec {
    @Test
    fun movementDuringHistoryReadPreventsSavingACalculation() = setup(object {
        val origin = createTempDirectory()
        lateinit var git: GitAdapter
        val patterns = with(VersionRegex.Defaults) { VersionRegex(none, patch, minor, major, null) }
    }) {
        git = trackingRelease(origin)
    } exercise {
        val core = TaggerCore(
            GitAdapter(projectDir, commandLogger = { command ->
                if (" log " in command) git.addCommitWithMessage("[patch] concurrent")
            }),
        )
        core.calculateNextVersion(true, false, patterns, false, "master", provenance = "required")
    } verifyAnd { result ->
        (result as VersionResult.Failure).message.contains("HEAD moved").assertIsEqualTo(true)
        readFromFile("$projectDir/.git/tagger-calculation").assertIsEqualTo(null)
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun movementDuringAnnotatedTagCreationLeavesBothTagsOnVerifiedCommit() = setup(object {
        val origin = createTempDirectory()
        lateinit var git: GitAdapter
    }) {
        git = trackingRelease(origin)
    } exercise {
        val original = git.headCommitId()
        val calculation = calculate()
        val core = TaggerCore(
            GitAdapter(projectDir, commandLogger = { command ->
                if ("tag --annotate" in command) git.addCommitWithMessage("[patch] concurrent")
            }),
        )
        val tag = core.tag("1.3.0", "master", "Test", "test@example.org", provenance = "required")
        Triple(original, calculation, tag)
    } verifyAnd { (original, calculation, tag) ->
        calculation.assertIsOfType<TestResult.Success>()
        tag.assertIsEqualTo(TagResult.Success)
        (git.headCommitId() != original).assertIsEqualTo(true)
        git.showTag(original)?.name.assertIsEqualTo("1.3.0")
        GitAdapter(origin).showTag(original)?.name.assertIsEqualTo("1.3.0")
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun helpTextEmphasizesCalculateVersionWorkflow() = setup(object {
        val command = cli()
    }) exercise {
        command.test("tag --help")
    } verify { result ->
        result.output.contains("calculate-version").assertIsEqualTo(true, "Help should reference calculate-version")
        result.output.contains("two-step workflow").assertIsEqualTo(true, "Help should mention two-step workflow")
        result.output.contains("--provenance=disabled").assertIsEqualTo(true, "Help should show how to supply an independent version")
    }

    @Test
    fun helpTextDocumentsEveryOutputFormatEnumForTag() = setup(object {
        val command = cli()
    }) exercise {
        command.test("tag --help")
    } verify { result ->
        val undocumentedFormats = OutputFormat.entries.filterNot { format ->
            result.output.contains(format.name.lowercase())
        }
        undocumentedFormats.assertIsEqualTo(
            emptyList(),
            "Tag help must document every OutputFormat enum value. Missing: $undocumentedFormats",
        )
    }

    override lateinit var projectDir: String

    override val addFileNames: Set<String> = emptySet()
    private lateinit var baseArguments: List<String>

    override fun configureWithDefaults() {
        baseArguments = listOf(
            "-q",
            "tag",
            "--release-branch=master",
            projectDir,
        )
    }

    override fun configureWithOverrides(
        releaseBranch: String?,
        userName: String?,
        userEmail: String?,
        warningsAsErrors: Boolean?,
        allowDetachedHead: Boolean?,
        pushScope: String?,
        failOnTagConflict: Boolean?,
        provenance: String?,
    ) {
        baseArguments = listOf("-q", "tag") +
            listOfNotNull(
                releaseBranch?.let { "--release-branch=$it" },
                userName?.let { "--user-name=$it" },
                userEmail?.let { "--user-email=$it" },
                warningsAsErrors?.let { "--warnings-as-errors=$it" },
                allowDetachedHead?.let { "--allow-detached-head=$it" },
                pushScope?.let { "--push-scope=$it" },
                failOnTagConflict?.let { "--fail-on-tag-conflict=$it" },
                provenance?.let { "--provenance=$it" },
            ) +
            listOf(projectDir)
    }

    override fun calculate(): TestResult {
        val result = cli().test(listOf("-q", "calculate-version", projectDir))
        return if (result.statusCode == 0) TestResult.Success(result.output) else TestResult.Failure(result.output)
    }

    private var injectedWarnings = emptyList<String>()

    override fun injectWarning(message: String) {
        injectedWarnings = injectedWarnings + message
    }

    override fun execute(version: String): TestResult {
        val test = cli(Tag(injectedWarnings))
            .test(baseArguments + "--version=$version")
        return if (test.statusCode == 0) {
            test
                .output
                .trim()
                .let { TestResult.Success(it) }
        } else {
            TestResult.Failure(test.output.trim())
        }
    }

    @Test
    fun withFormatJsonOutputsValidJson() = setup(object {
        val commits = listOf("init", "[patch] commit 1", "[patch] commit 2")
        val initialTag = "1.2.3"
    }) {
        initializeGitRepo(commits = commits, initialTag = initialTag)
        baseArguments = listOf(
            "tag",
            "--release-branch=master",
            "--format=json",
            "--provenance=disabled",
            "--user-name=Test User",
            "--user-email=test@example.com",
            "--version=1.2.4",
            projectDir,
        )
    } exercise {
        cli().test(baseArguments)
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, "Command failed. Stdout: ${result.stdout}\nStderr: ${result.stderr}\nOutput: ${result.output}")

        val json = Json.parseToJsonElement(result.stdout)
        json.jsonObject["status"]?.jsonPrimitive?.content.assertIsEqualTo("success", "Full output: ${result.stdout}")

        val data = json.jsonObject["data"]?.jsonObject ?: fail("Expected data object in JSON. Output: ${result.stdout}")
        data["tag"]?.jsonPrimitive?.content.assertIsEqualTo("1.2.4")
    }

    @Test
    fun withFormatJsonEscalatedWarningReturnsStructuredError() = setup(object {
        val warning = "Synthetic warning for escalation"
        val arguments = jsonTagArguments("--warnings-as-errors=true")
    }) {
        initializeGitRepo(commits = listOf("init", "[patch] commit 1"), initialTag = "1.2.3")
    } exercise {
        cli(Tag(listOf(warning))).test(arguments)
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        val json = Json.parseToJsonElement(result.stdout).jsonObject
        json["status"]?.jsonPrimitive?.content.assertIsEqualTo("error")
        json["code"]?.jsonPrimitive?.content.assertIsEqualTo("WARNINGS_AS_ERRORS")
        json["error"]?.jsonPrimitive?.content?.contains(warning).assertIsEqualTo(true, result.stdout)
        GitAdapter(projectDir).listAllTagNames().assertIsEqualTo(listOf("1.2.3"))
    }

    @Test
    fun withFormatJsonReportedWarningGoesToStderrAndLeavesStdoutParseable() = setup(object {
        val warning = "Synthetic warning for escalation"
        val arguments = jsonTagArguments()
    }) {
        initializeGitRepo(commits = listOf("init", "[patch] commit 1"), initialTag = "1.2.3")
    } exercise {
        cli(Tag(listOf(warning))).test(arguments)
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.stderr.contains(warning).assertIsEqualTo(true, result.stderr)
        Json.parseToJsonElement(result.stdout).jsonObject["status"]?.jsonPrimitive?.content.assertIsEqualTo("success")
    }

    private fun jsonTagArguments(vararg options: String) = listOf(
        "tag",
        "--release-branch=master",
        "--format=json",
        "--push-scope=all",
        "--fail-on-tag-conflict=false",
        "--provenance=disabled",
        "--user-name=Test User",
        "--user-email=test@example.com",
        "--version=1.2.4",
        projectDir,
    ) + options

    @Test
    fun withFormatJsonPushFailureReturnsTagError() = setup(object {
        val version = "1.2.4"
    }) {
        initializeRepoWithUnavailableRemote(
            commits = listOf("init", "[patch] commit 1"),
            initialTag = "1.2.3",
        )
        baseArguments = listOf(
            "tag",
            "--release-branch=master",
            "--format=json",
            "--provenance=disabled",
            "--user-name=Test User",
            "--user-email=test@example.com",
            "--warnings-as-errors=false",
            "--version=$version",
            projectDir,
        )
    } exercise {
        cli().test(baseArguments)
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)

        val json = Json.parseToJsonElement(result.stdout).jsonObject
        json["status"]?.jsonPrimitive?.content.assertIsEqualTo("error")
        json["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_ERROR")
        json["error"]
            ?.jsonPrimitive
            ?.content
            ?.contains("Command failed: git push --no-follow-tags -- origin refs/tags/$version:refs/tags/$version")
            .assertIsEqualTo(true)
    }

    @Test
    fun dryRunRejectsVersionThatDoesNotMatchCalculation() = setup(object {
        val origin = createTempDirectory()
    }) {
        trackingRelease(origin)
        calculate().assertIsOfType<TestResult.Success>()
    } exercise {
        cli().test(listOf("-q", "tag", projectDir, "--version=1.3.1", "--dry-run=true"))
    } verifyAnd { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        result.output.contains("Expected 1.3.0").assertIsEqualTo(true, result.output)
        result.output.contains("got 1.3.1").assertIsEqualTo(true, result.output)
        GitAdapter(projectDir).listAllTagNames().assertIsEqualTo(listOf("1.2.0"))
        GitAdapter(origin).listAllTagNames().assertIsEqualTo(emptyList())
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun dryRunWithAnotherTagOnHeadReportsJsonErrorAndExitsZeroWhenWarningsAreAllowed() = setup(object {}) {
        initializeGitRepo(commits = listOf("init"), initialTag = "1.0.3")
    } exercise {
        cli().test(conflictArguments() + listOf("--dry-run=true", "--fail-on-tag-conflict=false"))
    } verify { result ->
        val json = Json.parseToJsonElement(result.stdout).jsonObject
        json["status"]?.jsonPrimitive?.content.assertIsEqualTo("error")
        json["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_ERROR")
        json["error"]?.jsonPrimitive?.content?.contains("1.0.3").assertIsEqualTo(true, result.stdout)
        result.statusCode.assertIsEqualTo(0, result.output)
    }

    @Test
    fun configuredTagConflictFailsEvenInDryRunWhenWarningsAreAllowed() = setup(object {}) {
        initializeGitRepo(commits = listOf("init"), initialTag = "1.0.3")
        """{"failOnTagConflict":true}""".writeToFile("$projectDir/.zgt")
    } exercise {
        cli().test(conflictArguments() + "--dry-run=true")
    } verify { result ->
        val json = Json.parseToJsonElement(result.stdout).jsonObject
        json.getValue("status").jsonPrimitive.content.assertIsEqualTo("error")
        json["code"]?.jsonPrimitive?.content.assertIsEqualTo("TAG_ERROR")
        val error = json.getValue("error").jsonPrimitive.content
        error.contains("1.0.3").assertIsEqualTo(true, error)
        result.statusCode.assertIsEqualTo(1, result.output)
        error.contains("1.0.9").assertIsEqualTo(true, error)
    }

    private fun conflictArguments(branch: String = "master", strict: Boolean = false) = listOf(
        "tag",
        projectDir,
        "--version=1.0.9",
        "--release-branch=$branch",
        "--push-scope=requested",
        "--provenance=disabled",
        "--format=json",
        "--warnings-as-errors=$strict",
    )

    @Test
    fun strictWrongBranchCannotHideAnOptedInTagConflict() = setup(object {}) {
        initializeGitRepo(commits = listOf("init"), initialTag = "1.0.3")
    } exercise {
        cli().test(conflictArguments(branch = "main", strict = true) + "--fail-on-tag-conflict=true")
    } verify { result ->
        val json = Json.parseToJsonElement(result.stdout).jsonObject
        result.statusCode.assertIsEqualTo(1, result.output)
        json.getValue("error").jsonPrimitive.content.assertIsEqualTo("Cannot create tag '1.0.9' because HEAD is already tagged '1.0.3'.")
    }

    @Test
    fun wrongBranchSkipsByDefaultWhenWarningsAreAllowed() = setup(object {}) {
        initializeGitRepo(commits = listOf("init"))
    } exercise {
        cli().test(conflictArguments(branch = "main"))
    } verify { result ->
        val json = Json.parseToJsonElement(result.stdout).jsonObject
        result.statusCode.assertIsEqualTo(0, result.output)
        json.getValue("status").jsonPrimitive.content.assertIsEqualTo("skipped")
        json.getValue("reason").jsonPrimitive.content.assertIsEqualTo("skipping tag due to not on release branch main - branch was master")
    }

    @Test
    fun strictWrongBranchWithConflictCheckingStillFails() = setup(object {}) {
        initializeGitRepo(commits = listOf("init"))
    } exercise {
        cli().test(conflictArguments(branch = "main", strict = true) + "--fail-on-tag-conflict=true")
    } verify { result ->
        val json = Json.parseToJsonElement(result.stdout).jsonObject
        result.statusCode.assertIsEqualTo(1, result.output)
        json.getValue("status").jsonPrimitive.content.assertIsEqualTo("error")
        json.getValue("error").jsonPrimitive.content.contains("not on release branch main").assertIsEqualTo(true, result.stdout)
    }

    @Test
    fun conflictCheckAcceptsRequestedLightweightTagAlongsideAnotherTag() = setup(object {}) {
        initializeGitRepo(commits = listOf("init"), initialTag = "1.0.3")
        runProcess(listOf("git", "tag", "1.0.9"), projectDir)
    } exercise {
        cli().test(conflictArguments() + "--fail-on-tag-conflict=true")
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        Json.parseToJsonElement(result.stdout).jsonObject.getValue("status").jsonPrimitive.content.assertIsEqualTo("success")
    }

    @Test
    fun dryRunReportsSkippedPushWhenTagAlreadyExistsLocally() = setup(object {
        val origin = createTempDirectory()
    }) {
        val git = trackingRelease(origin)
        calculate().assertIsOfType<TestResult.Success>()
        git.newAnnotatedTag("1.3.0", "HEAD", "Test", "test@example.org")
    } exercise {
        cli().test(listOf("-q", "tag", projectDir, "--version=1.3.0", "--dry-run=true"))
    } verifyAnd { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.stdout.contains("Would skip push").assertIsEqualTo(true, result.output)
        GitAdapter(origin).listAllTagNames().assertIsEqualTo(emptyList())
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun emptyPushDefaultDoesNotFallBackToOriginForRequestedTag() = setup(object {
        val origin = createTempDirectory()
    }) {
        val git = trackingRelease(origin)
        calculate().assertIsOfType<TestResult.Success>()
        git.config("remote.pushDefault", "")
    } exercise {
        cli().test(listOf("-q", "tag", projectDir, "--version=1.3.0", "--push-scope=requested"))
    } verifyAnd { result ->
        GitAdapter(origin).listAllTagNames().assertIsEqualTo(emptyList())
        GitAdapter(projectDir).listAllTagNames().assertIsEqualTo(listOf("1.2.0"))
        result.output.contains("No configured push destination").assertIsEqualTo(true, result.output)
        result.statusCode.assertIsEqualTo(1, result.output)
    } teardown {
        removeDirectory(origin)
    }

    @Test
    fun dryRunAndDefaultPushExcludeOtherTagsAtConfiguredDestination() = comparePublication(
        options = listOf("--fail-on-tag-conflict=true"),
        policy = "only refs/tags/1.3.0",
        expectedTags = setOf("1.3.0"),
    )

    @Test
    fun dryRunAndExplicitAllPushIncludeUnpublishedTagsAtConfiguredDestination() = comparePublication(
        options = listOf("--push-scope=all"),
        policy = "all local tags",
        expectedTags = setOf("1.2.0", "1.3.0", "private-note"),
    )

    private fun comparePublication(options: List<String>, policy: String, expectedTags: Set<String>) = setup(object {
        val origin = createTempDirectory()
        val releases = createTempDirectory()
        val args = listOf("-q", "tag", projectDir, "--version=1.3.0") + options
        lateinit var before: Refs
        fun snapshot() = Refs(refs(projectDir), refs(origin), refs(releases))
    }) {
        val git = trackingRelease(origin)
        runProcess(listOf("git", "init", "--bare"), releases)
        runProcess(listOf("git", "remote", "add", "releases", releases), projectDir)
        git.config("remote.pushDefault", "releases")
        git.config("push.followTags", "true")
        calculate().assertIsOfType<TestResult.Success>()
        git.newAnnotatedTag("private-note", "HEAD~1", "Test", "test@example.org")
        before = snapshot()
    } exercise {
        object {
            val preview = cli().test(args + "--dry-run=true")
            val afterPreview = snapshot()
            val live = cli().test(args)
        }
    } verifyAnd { result ->
        val preview = result.preview
        preview.statusCode.assertIsEqualTo(0, preview.output)
        preview.stdout.contains("Would create annotated tag '1.3.0'").assertIsEqualTo(true)
        preview.stdout.contains(policy).assertIsEqualTo(true)
        preview.stdout.contains("Git selects the push destination").assertIsEqualTo(true)
        preview.stdout.contains("no changes made").assertIsEqualTo(true)
        result.afterPreview.assertIsEqualTo(before)

        result.live.statusCode.assertIsEqualTo(0, result.live.output)
        val after = snapshot()
        val requested = "refs/tags/1.3.0"
        val tag = after.local.getValue(requested)
        tag.peeled.assertIsEqualTo(GitAdapter(projectDir).headCommitId())
        (after.local - requested).assertIsEqualTo(before.local)
        after.origin.assertIsEqualTo(before.origin)
        val expectedRefs = expectedTags.map { "refs/tags/$it" }.associateWith { after.local.getValue(it) }
        after.releases.assertIsEqualTo(expectedRefs)
    } teardown {
        removeDirectory(origin)
        removeDirectory(releases)
    }

    private data class Ref(val objectId: String, val peeled: String)

    private data class Refs(
        val local: Map<String, Ref>,
        val origin: Map<String, Ref>,
        val releases: Map<String, Ref>,
    )

    private fun refs(directory: String) = runProcess(
        listOf("git", "for-each-ref", "--format=%(refname) %(objectname) %(*objectname)"),
        directory,
    ).lineSequence().filter(String::isNotBlank).associate {
        val (name, id, peeled) = it.split(" ")
        name to Ref(id, peeled)
    }

    @Test
    fun helpTextMentionsConfigFile() = setup(object {
        val cli = cli()
    }) exercise {
        cli.test("tag --help")
    } verify { result ->
        result.output.contains(".tagger").assertIsEqualTo(true, "Help should mention .tagger config file")
        result.output.contains(Regex("configuration|config file|settings")).assertIsEqualTo(true)
    }

    @Test
    fun helpTextExplainsReleaseBranchCanComeFromConfig() = setup(object {
        val cli = cli()
    }) exercise {
        cli.test("tag --help")
    } verify { result ->
        result.output.contains("--release-branch").assertIsEqualTo(true)
        result.output.contains(Regex("Required\\s+unless\\s+provided\\s+in\\s+\\.tagger")).assertIsEqualTo(true)
    }
}
