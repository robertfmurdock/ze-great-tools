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
import java.io.StringWriter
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

    private fun runner(vararg arguments: String) = GradleRunner.create().withProjectDir(File(projectDir)).withPluginClasspath()
        .withArguments(reports + listOf("--continue", "--configuration-cache") + arguments)

    /** What a caller can redirect separately. TestKit's own output merges the streams. */
    private data class Streams(val stdout: String, val stderr: String)

    private fun GradleRunner.buildCapturingStreams(): Streams {
        val stdout = StringWriter()
        val stderr = StringWriter()
        forwardStdOutput(stdout).forwardStdError(stderr).build()
        return Streams("$stdout", "$stderr")
    }

    private fun BuildResult.outcomes() = reports.map { task(":$it")?.outcome }

    private fun BuildResult.count(text: String) = output.lines().count { text in it }

    @Test
    fun byDefaultEachReportWritesItsDataAndWarnsOnStdout() = setup(object {}) exercise {
        runner().buildCapturingStreams()
    } verify { normal ->
        normal.stdout.lines().filter { SYNTHETIC in it }
            .assertIsEqualTo(listOf("WARNING: $SYNTHETIC", "WARNING: $SYNTHETIC"), normal.stdout)
        normal.stderr.assertIsEqualTo("")
        writtenReports().assertIsEqualTo(listOf("current.json", "all.json"))
    }

    @Test
    fun quietReportsReusingANormalRunsConfigurationWriteTheirDataAndWarnOnlyOnStderr() = setup(object {}) {
        // Reuse skips configuration. A quiet run that configured again would print this on stdout.
        File(projectDir, "build.gradle.kts").appendText("\nprintln(\"Configuring\")\n")
        runner().build()
        File(projectDir, "build/digger").deleteRecursively()
    } exercise {
        runner("-q").buildCapturingStreams()
    } verify { quiet ->
        quiet.assertIsEqualTo(Streams(stdout = "", stderr = "WARNING: $SYNTHETIC\nWARNING: $SYNTHETIC\n"))
        writtenReports().assertIsEqualTo(listOf("current.json", "all.json"))
    }

    private fun writtenReports() = listOf("current.json", "all.json").filter { File(projectDir, "build/digger/$it").isFile }

    @Test
    fun extensionSettingFailsEachReportNamingTheWarning() = setup(object {}) {
        writeBuild(warningsAsErrors = true)
    } exercise {
        runner("-q").buildAndFail()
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
        runner("-q").buildAndFail()
    } verify { result ->
        result.count(ESCALATED).assertIsEqualTo(2, result.output)
    }

    @Test
    fun explicitFalseInTheExtensionOverridesTheSettingsFile() = setup(object {}) {
        File(projectDir, ".digger").writeText("""{"warningsAsErrors":true}""")
        writeBuild(warningsAsErrors = false)
    } exercise {
        runner("-q").build()
    } verify { result ->
        result.outcomes().assertIsEqualTo(listOf(TaskOutcome.SUCCESS, TaskOutcome.SUCCESS), result.output)
    }
}
