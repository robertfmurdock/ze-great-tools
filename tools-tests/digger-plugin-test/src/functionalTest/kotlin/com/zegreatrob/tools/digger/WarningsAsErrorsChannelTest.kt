package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.removeDirectory
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

// A synthetic warning keeps these escalation checks independent of any real warning Digger raises today.
private const val SYNTHETIC = "synthetic warning for escalation"
private const val ESCALATED = "Warnings escalated to errors because warningsAsErrors is enabled: $SYNTHETIC"

class WarningsAsErrorsChannelTest {
    private lateinit var projectDir: String
    private val reports = listOf("currentContributionData", "allContributionData")

    @BeforeTest
    fun prepare() {
        projectDir = createTempDirectory()
        File(projectDir, "settings.gradle").writeText("")
        File(projectDir, ".gitignore").writeText(".gradle\nbuild\n")
        writeBuild(warningsAsErrors = null)
        initializeGitRepo(projectDir, projectDir, setOf("settings.gradle", "build.gradle.kts", ".gitignore"), listOf("init"))
    }

    @AfterTest
    fun cleanup() = removeDirectory(projectDir)

    private fun writeBuild(warningsAsErrors: Boolean?) = File(projectDir, "build.gradle.kts").writeText(
        """
        plugins { id("com.zegreatrob.tools.digger") }
        digger {
            requireFreshTags.set(false)
            ${warningsAsErrors?.let { "warningsAsErrors.set($it)" }.orEmpty()}
        }
        @OptIn(com.zegreatrob.tools.InternalToolsApi::class)
        tasks.named<com.zegreatrob.tools.digger.CurrentContributionData>("currentContributionData") { configurationWarnings.add("$SYNTHETIC") }
        @OptIn(com.zegreatrob.tools.InternalToolsApi::class)
        tasks.named<com.zegreatrob.tools.digger.AllContributionData>("allContributionData") { configurationWarnings.add("$SYNTHETIC") }
        """.trimIndent(),
    )

    private fun runner() = GradleRunner.create().withProjectDir(File(projectDir)).withPluginClasspath()
        .withArguments(reports + listOf("--continue", "--configuration-cache", "--warn"))

    private fun BuildResult.outcomes() = reports.map { task(":$it")?.outcome }

    private fun BuildResult.count(text: String) = output.lines().count { text in it }

    @Test
    fun byDefaultEachReportPrintsTheWarningAndWritesItsData() = setup(object {}) exercise {
        runner().build()
    } verify { result ->
        result.count("WARNING: $SYNTHETIC").assertIsEqualTo(2, result.output)
        listOf("current.json", "all.json").map { File(projectDir, "build/digger/$it").isFile }
            .assertIsEqualTo(listOf(true, true))
    }

    @Test
    fun extensionSettingFailsEachReportNamingTheWarning() = setup(object {}) {
        writeBuild(warningsAsErrors = true)
    } exercise {
        runner().buildAndFail()
    } verify { result ->
        result.outcomes().assertIsEqualTo(listOf(TaskOutcome.FAILED, TaskOutcome.FAILED), result.output)
        result.count(ESCALATED).assertIsEqualTo(2, result.output)
        File(projectDir, "build/digger").listFiles()?.map { it.name }.orEmpty().filter { it.endsWith(".json") }
            .assertIsEqualTo(emptyList())
    }

    @Test
    fun settingsFileEnablesEscalation() = setup(object {}) {
        File(projectDir, ".digger").writeText("""{"warningsAsErrors":true}""")
    } exercise {
        runner().buildAndFail()
    } verify { result ->
        result.count(ESCALATED).assertIsEqualTo(2, result.output)
    }

    @Test
    fun explicitFalseInTheExtensionOverridesTheSettingsFile() = setup(object {}) {
        File(projectDir, ".digger").writeText("""{"warningsAsErrors":true}""")
        writeBuild(warningsAsErrors = false)
    } exercise {
        runner().build()
    } verify { result ->
        result.outcomes().assertIsEqualTo(listOf(TaskOutcome.SUCCESS, TaskOutcome.SUCCESS), result.output)
    }
}
