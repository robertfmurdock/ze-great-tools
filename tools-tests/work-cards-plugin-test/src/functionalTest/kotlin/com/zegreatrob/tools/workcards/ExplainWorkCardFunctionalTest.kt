package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.ExplainOutcome
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.io.StringWriter

class ExplainWorkCardFunctionalTest : ExplainWorkCardTestSpec {
    override lateinit var workspace: TestWorkspace

    private var sectionOptions = emptyList<String>()

    override fun configure(settings: WorkCardSettings) {
        sectionOptions = listOfNotNull(settings.section?.let { "--section=$it" })
        writeFile("settings.gradle.kts", "")
        writeFile("build.gradle.kts", workCardsBuildScript(settings))
    }

    override fun explain(cardId: String): ExplainOutcome {
        val result = workCardsRunner(workspace, "explainWorkCard", "--card=$cardId", *sectionOptions.toTypedArray(), "-q").run()
        return if (result.task(":explainWorkCard")?.outcome == TaskOutcome.SUCCESS) {
            ExplainOutcome.Report(result.output.removeSuffix("\n"))
        } else {
            ExplainOutcome.Failure(result.output)
        }
    }
}

fun workCardsRunner(workspace: TestWorkspace, vararg arguments: String) = workCardsRunner(File(workspace.path), *arguments)

fun workCardsRunner(projectDir: File, vararg arguments: String): GradleRunner = GradleRunner.create()
    .withPluginClasspath()
    .withProjectDir(projectDir)
    .withArguments(*arguments)

/** What a caller can redirect separately. TestKit's own output merges the streams. */
data class Streams(val stdout: String, val stderr: String)

fun GradleRunner.runCapturingStreams(): Streams {
    val stdout = StringWriter()
    val stderr = StringWriter()
    forwardStdOutput(stdout).forwardStdError(stderr).run()
    return Streams("$stdout", "$stderr")
}

fun workCardsBuildScript(settings: WorkCardSettings) = listOfNotNull(
    "plugins { id(\"com.zegreatrob.tools.work-cards\") }",
    "workCards {",
    settings.activeDirectory?.let { "    activeDirectory.set(\"$it\")" },
    settings.archivedDirectory?.let { "    archivedDirectory.set(\"$it\")" },
    "}",
).joinToString("\n")
