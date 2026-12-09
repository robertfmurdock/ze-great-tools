package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.ExplainOutcome
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File

class ExplainWorkCardFunctionalTest : ExplainWorkCardTestSpec {
    override lateinit var workspace: File

    override fun configure(settings: WorkCardSettings) {
        writeFile("settings.gradle.kts", "")
        writeFile("build.gradle.kts", workCardsBuildScript(settings))
    }

    override fun explain(cardId: String): ExplainOutcome {
        val result = workCardsRunner(workspace, "explainWorkCard", "-Pcard=$cardId", "-q").run()
        return if (result.task(":explainWorkCard")?.outcome == TaskOutcome.SUCCESS) {
            ExplainOutcome.Report(result.output.removeSuffix("\n"))
        } else {
            ExplainOutcome.Failure(result.output)
        }
    }
}

fun workCardsRunner(projectDir: File, vararg arguments: String): GradleRunner = GradleRunner.create()
    .withPluginClasspath()
    .withProjectDir(projectDir)
    .withArguments(*arguments)

fun workCardsBuildScript(settings: WorkCardSettings) = listOfNotNull(
    "plugins { id(\"com.zegreatrob.tools.work-cards\") }",
    "workCards {",
    settings.activeDirectory?.let { "    activeDirectory.set(\"$it\")" },
    settings.archivedDirectory?.let { "    archivedDirectory.set(\"$it\")" },
    settings.idPrefix?.let { "    idPrefix.set(\"$it\")" },
    settings.idAliases.takeIf { it.isNotEmpty() }
        ?.joinToString(prefix = "    idAliases.addAll(", postfix = ")") { "\"$it\"" },
    settings.guidance?.let { "    guidance.set(\"$it\")" },
    "}",
).joinToString("\n")
