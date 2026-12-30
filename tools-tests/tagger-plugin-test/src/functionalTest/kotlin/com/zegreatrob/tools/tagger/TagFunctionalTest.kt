package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.tagger.core.TagErrors
import com.zegreatrob.tools.tagger.core.TagWarnings
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import kotlin.test.Test

class TagFunctionalTest : TagTestSpec {

    override lateinit var projectDir: String

    private val buildFile by lazy { "$projectDir/build.gradle.kts" }
    private val settingsFile by lazy { "$projectDir/settings.gradle" }
    private val ignoreFile by lazy { "$projectDir/.gitignore" }
    override val addFileNames: Set<String>
        get() = setOf(buildFile, settingsFile, ignoreFile).map { it.split("/").last() }.toSet()

    private fun setup() {
        File(settingsFile).writeText("")
        File(ignoreFile).writeText(".gradle")
    }

    override fun configureWithDefaults() {
        setup()
        File(buildFile).writeText(
            """
            plugins {
                id("com.zegreatrob.tools.tagger")
            }
            tagger {
                releaseBranch = "master"
            }
            """.trimIndent(),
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
        setup()
        File(buildFile).writeText(
            """
            plugins {
                id("com.zegreatrob.tools.tagger")
            }
            tagger {
                ${if (releaseBranch != null) "releaseBranch = \"$releaseBranch\"" else ""}
                ${if (userName != null) "userName = \"$userName\"" else ""}
                ${if (userEmail != null) "userEmail = \"$userEmail\"" else ""}
                ${if (warningsAsErrors != null) "warningsAsErrors.set($warningsAsErrors)" else ""}
                ${if (allowDetachedHead != null) "allowDetachedHead = $allowDetachedHead" else ""}
                ${if (pushScope != null) "pushScope.set(\"$pushScope\")" else ""}
                ${if (failOnTagConflict != null) "failOnTagConflict.set($failOnTagConflict)" else ""}
                ${if (provenance != null) "provenance.set(\"$provenance\")" else ""}
            }
            """.trimIndent(),
        )
    }

    override fun injectWarning(message: String) {
        File("$projectDir/build.gradle.kts").appendText(
            """

            tasks.named<com.zegreatrob.tools.tagger.TagVersion>("tag") {
                @OptIn(com.zegreatrob.tools.InternalToolsApi::class)
                configurationWarnings.add("$message")
            }
            """.trimIndent(),
        )
    }

    override fun calculate(): TestResult = ConfigFileFunctionalTestSupport.gradleOutput(projectDir, "calculateVersion")
        .fold({ TestResult.Success(it) }, { TestResult.Failure(it.message.orEmpty()) })

    @Test
    fun snapshotAtTagRealizationCannotPublishAfterAStableVersionIsAssigned() = setup(object {
        lateinit var git: GitAdapter
    }) {
        configureWithDefaults()
        File(buildFile).appendText(
            """

            version = "1.2.3-SNAPSHOT"
            tasks.named("tag").get()
            version = "1.2.3"
            tagger.githubReleaseEnabled.set(true)
            tasks.register("publish")
            tasks.withType<Exec>().configureEach { doFirst { error("Unexpected GitHub invocation") } }
            """.trimIndent(),
        )
        git = initializeGitRepo(listOf("init", "[patch] change"))
    } exercise {
        releaseRunner("--configuration-cache").build()
    } verify { result ->
        result.task(":tag")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.task(":release")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.task(":githubRelease")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.task(":publish").assertIsEqualTo(null)
        git.listAllTagNames().assertIsEqualTo(emptyList())
    }

    @Test
    fun conflictingReleaseVersionStopsBeforeTagging() = setup(object {
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org")
        File(buildFile).appendText(
            """

            tasks.named<com.zegreatrob.tools.tagger.ReleaseVersion>("release") {
                versionProperty.set(providers.gradleProperty("candidate"))
            }
            """.trimIndent(),
        )
        git = initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        releaseRunner("-Pversion=1.2.1", "-Pcandidate=1.2.1-SNAPSHOT").buildAndFail()
    } verify { result ->
        result.output.contains("Configure tagger.releaseVersion").assertIsEqualTo(true, result.output)
        git.listAllTagNames().assertIsEqualTo(listOf("1.2.0"))
    }

    @Test
    fun legacyVersionAssignmentsStillTagTheRequestedVersion() = setup(object {
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org")
        File(buildFile).appendText(
            """

            tasks.named<com.zegreatrob.tools.tagger.TagVersion>("tag") { version = "1.2.1" }
            tasks.named<com.zegreatrob.tools.tagger.ReleaseVersion>("release") { version = "1.2.1" }
            """.trimIndent(),
        )
        git = initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        releaseRunner("-Pversion=1.2.9", "-Porg.gradle.kotlin.dsl.allWarningsAsErrors=true", "--configuration-cache").build()
    } verify { result ->
        result.task(":release")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        git.listAllTagNames().sorted().assertIsEqualTo(listOf("1.2.0", "1.2.1"))
    }

    @Test
    fun lazySnapshotVersionSkipsTagAndReleaseWithoutPublishing() = setup(object {
        lateinit var git: GitAdapter
    }) {
        configureWithDefaults()
        File(buildFile).appendText(
            """

            val candidate = objects.property<String>()
            tagger.releaseVersion.set(candidate)
            tasks.register("publish")
            tasks.named("tag").get()
            tasks.named("release").get()
            candidate.set("1.2.3-SNAPSHOT")
            """.trimIndent(),
        )
        git = initializeGitRepo(listOf("init", "[patch] change"))
    } exercise {
        releaseRunner("-Pversion=1.2.3", "--configuration-cache").build()
    } verify { result ->
        result.task(":tag")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.task(":release")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.task(":publish").assertIsEqualTo(null)
        git.listAllTagNames().assertIsEqualTo(emptyList())
    }

    @Test
    fun snapshotTagTaskIsSkippedEvenWhenWarningsAreErrors() = setup(object {
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", warningsAsErrors = true)
        git = initializeGitRepo(listOf("init", "[patch] change"))
    } exercise {
        tagRunner("1.0.1-SNAPSHOT", "--configuration-cache").build()
    } verify { result ->
        result.task(":tag")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        git.listAllTagNames().assertIsEqualTo(emptyList())
    }

    @OptIn(InternalToolsApi::class)
    @Test
    fun omittedReleaseSettingsWarnWhenTheConfigurationCacheIsStoredAndReused() = setup(object {
        val runner = tagRunner("1.2.1", "--configuration-cache")
        val warnings = listOf(TagWarnings.OMITTED_PUSH_SCOPE, TagWarnings.OMITTED_PROVENANCE, TagWarnings.OMITTED_CONFLICT_CHECK)
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", provenance = null, failOnTagConflict = null)
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        listOf(runner.build().output, runner.build().output)
    } verify { (stored, reused) ->
        reused.contains("Reusing configuration cache").assertIsEqualTo(true, reused)
        listOf(stored, reused).forEach { output ->
            output.lines().filter { it.startsWith("WARNING: ") }.assertIsEqualTo(warnings.map { "WARNING: $it" }, output)
        }
    }

    @OptIn(InternalToolsApi::class)
    @Test
    fun explicitTagSettingsStayQuietWhenCalculationFreezesDefaultProvenance() = setup(object {
        val runner = tagRunner("1.2.1", "calculateVersion", "--configuration-cache")
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", provenance = null, failOnTagConflict = null)
        File(buildFile).appendText(
            """

            tasks.calculateVersion { provenance.finalizeValue() }
            tasks.tag {
                mustRunAfter(tasks.calculateVersion)
                pushScope.set("all")
                provenance.set("disabled")
                failOnTagConflict.set(false)
                warningsAsErrors.set(true)
            }
            """.trimIndent(),
        )
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        runner.build()
    } verify { result ->
        result.task(":tag")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        result.output.lines().filter { it.startsWith("WARNING: ") }.assertIsEqualTo(listOf("WARNING: ${TagWarnings.OMITTED_PROVENANCE}"), result.output)
    }

    @OptIn(InternalToolsApi::class)
    @Test
    fun wiringProvenanceDirectlyToTheExtensionStillWarnsWhenFrozen() = setup(object {
        val runner = tagRunner("1.2.1")
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", pushScope = "all", provenance = null, failOnTagConflict = false)
        File(buildFile).appendText(
            """

            tasks.tag {
                provenance.set(project.tagger.provenance)
                provenance.finalizeValue()
            }
            """.trimIndent(),
        )
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        runner.build()
    } verify { result ->
        result.output.lines().filter { it.startsWith("WARNING: ") }.assertIsEqualTo(listOf("WARNING: ${TagWarnings.OMITTED_PROVENANCE}"), result.output)
    }

    @OptIn(InternalToolsApi::class)
    @Test
    fun frozenProvenanceAndOverriddenConflictDefaultBothWarnAfterAnEarlyRead() = setup(object {
        val runner = tagRunner("1.2.1")
        val warnings = listOf(TagWarnings.OMITTED_PROVENANCE, TagWarnings.OMITTED_CONFLICT_CHECK)
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", provenance = null, failOnTagConflict = null)
        File(buildFile).appendText(
            """

            tagger.provenance.finalizeValue()
            tasks.tag {
                pushScope.set("all")
                failOnTagConflict.get()
                failOnTagConflict.set(true)
            }
            """.trimIndent(),
        )
        initializeGitRepo(listOf("init"), "1.2.0")
    } exercise {
        runner.buildAndFail()
    } verify { result ->
        result.output.contains("Cannot create tag '1.2.1' because HEAD is already tagged '1.2.0'.").assertIsEqualTo(true, result.output)
        result.output.lines().filter { it.startsWith("WARNING: ") }.assertIsEqualTo(warnings.map { "WARNING: $it" }, result.output)
    }

    @Test
    fun escalatedWarningPreventsTheTagWhenTheConfigurationCacheIsStoredAndReused() = setup(object {
        val runner = tagRunner("1.2.1", "--configuration-cache")
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", warningsAsErrors = true, pushScope = "all")
        injectWarning("Synthetic warning")
        git = initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        listOf(runner.buildAndFail().output, runner.buildAndFail().output)
    } verify { (stored, reused) ->
        reused.contains("Reusing configuration cache").assertIsEqualTo(true, reused)
        listOf(stored, reused)
            .map { it.contains("Warnings escalated to errors because warningsAsErrors is enabled: Synthetic warning") }
            .assertIsEqualTo(listOf(true, true), stored + reused)
        git.listAllTagNames().assertIsEqualTo(listOf("1.2.0"))
    }

    @Test
    fun normalRunWarnsOnStdout() = setup(object {}) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", pushScope = "all")
        injectWarning("Synthetic warning")
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        tagRunner("1.2.1").buildCapturingStreams()
    } verify { normal ->
        normal.stdout.lines().filter { "Synthetic warning" in it }.assertIsEqualTo(listOf("WARNING: Synthetic warning"), normal.stdout)
        normal.stderr.assertIsEqualTo("")
    }

    @Test
    fun quietRunTagsAndWarnsOnlyOnStderr() = setup(object {
        lateinit var git: GitAdapter
    }) {
        configureWithOverrides(releaseBranch = "master", userName = "Test", userEmail = "test@example.org", pushScope = "all")
        injectWarning("Synthetic warning")
        git = initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        tagRunner("1.2.1", "-q").buildCapturingStreams()
    } verify { quiet ->
        quiet.assertIsEqualTo(Streams(stdout = "", stderr = "WARNING: Synthetic warning\n"))
        git.listAllTagNames().sorted().assertIsEqualTo(listOf("1.2.0", "1.2.1"))
    }

    // Belongs to the skip message. Remove it with that message.
    @OptIn(InternalToolsApi::class)
    @Test
    fun skippingATagOffTheReleaseBranchIsReportedOnStderrWhenQuiet() = setup(object {
        val skipped = TagErrors.wrapper(TagErrors.skipMessageNotOnReleaseBranch("trunk", "master"))
    }) {
        configureWithOverrides(releaseBranch = "trunk", pushScope = "all")
        initializeGitRepo(listOf("init", "[patch] change"), "1.2.0")
    } exercise {
        tagRunner("1.2.1", "-q").buildCapturingStreams()
    } verify { quiet ->
        quiet.assertIsEqualTo(Streams(stdout = "", stderr = "$skipped\n"))
    }

    private fun releaseRunner(vararg arguments: String) = GradleRunner.create()
        .withPluginClasspath()
        .withArguments("release", *arguments)
        .withProjectDir(File(projectDir))

    private fun tagRunner(version: String, vararg arguments: String) = GradleRunner.create()
        .withPluginClasspath()
        .withArguments("tag", "-Pversion=$version", *arguments)
        .withProjectDir(File(projectDir))

    override fun execute(version: String): TestResult = try {
        val result = tagRunner(version).build()
        result.output.trim().let(TestResult::Success)
    } catch (e: Exception) {
        TestResult.Failure(e.message!!.trim())
    }
}
