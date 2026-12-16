package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Outcome
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Settings
import org.gradle.testkit.runner.TaskOutcome
import org.gradle.testkit.runner.UnexpectedBuildFailure
import kotlin.test.Test

class ListWorkCardsFunctionalTest : ListWorkCardsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun configure(settings: Settings) {
        writeFile("settings.gradle.kts", "")
        writeFile("build.gradle.kts", workCardsBuildScript(WorkCardSettings(settings.activeDirectory, settings.archivedDirectory)))
    }

    override fun list(status: String?): Outcome {
        val arguments = listOf("listWorkCards", "-q") + listOfNotNull(status?.let { "--card-status=$it" })
        val runner = workCardsRunner(workspace, *arguments.toTypedArray())
        val result = try {
            runner.build()
        } catch (failure: UnexpectedBuildFailure) {
            return Outcome.Failure(failure.buildResult.output)
        }
        result.task(":listWorkCards")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS, result.output)
        return Outcome.Report(result.output.trimEnd())
    }

    @Test
    fun unknownStatusFails() = setup(object {}) {
        configure(Settings())
        writeFile("agents.d/work/TOOL-1-active.md", "# Active")
        writeFile("agents.d/work_completed/TOOL-2-old.md", "# Archived")
    } exercise {
        workCardsRunner(workspace, "listWorkCards", "--card-status=pending", "-q").buildAndFail()
    } verify { result ->
        result.output.contains("Problem configuring option 'card-status'").assertIsEqualTo(true, result.output)
        result.output.contains("Cannot convert string value 'pending' to an enum value").assertIsEqualTo(true, result.output)
    }
}
