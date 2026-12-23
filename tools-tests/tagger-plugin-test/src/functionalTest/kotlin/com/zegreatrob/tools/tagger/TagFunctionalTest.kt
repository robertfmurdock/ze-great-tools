package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.GitAdapter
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

    private fun tagRunner(version: String, vararg arguments: String) = GradleRunner.create()
        .withPluginClasspath()
        .forwardOutput()
        .withArguments("tag", "-Pversion=$version", *arguments)
        .withProjectDir(File(projectDir))

    override fun execute(version: String): TestResult = try {
        val result = tagRunner(version).build()
        result.output.trim().let(TestResult::Success)
    } catch (e: Exception) {
        TestResult.Failure(e.message!!.trim())
    }
}
