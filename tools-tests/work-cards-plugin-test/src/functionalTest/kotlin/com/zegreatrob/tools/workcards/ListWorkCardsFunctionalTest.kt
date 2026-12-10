package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Outcome
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Settings
import org.gradle.testkit.runner.TaskOutcome
import java.io.File

class ListWorkCardsFunctionalTest : ListWorkCardsTestSpec {
    override lateinit var workspace: File

    override fun configure(settings: Settings) {
        writeFile("settings.gradle.kts", "")
        writeFile("build.gradle.kts", workCardsBuildScript(WorkCardSettings(settings.activeDirectory, settings.archivedDirectory)))
    }

    override fun list(status: String?): Outcome {
        val arguments = listOf("listWorkCards", "-q") + listOfNotNull(status?.let { "--card-status=$it" })
        val result = runCatching { workCardsRunner(workspace, *arguments.toTypedArray()).build() }
        val output = result.getOrNull()?.output ?: result.exceptionOrNull()?.message.orEmpty()
        return if (result.getOrNull()?.task(":listWorkCards")?.outcome == TaskOutcome.SUCCESS) {
            Outcome.Report(output.trimEnd())
        } else {
            Outcome.Failure(output)
        }
    }
}
