package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Outcome
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Settings
import com.zegreatrob.tools.workcards.TestWorkspace

class ListWorkCardsSettingsFileCliTest : ListWorkCardsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun configure(settings: Settings) {
        workspace.writeSettingsFile(
            "activeDirectory" to settings.activeDirectory?.jsonString(),
            "archivedDirectory" to settings.archivedDirectory?.jsonString(),
        )
    }

    override fun list(status: String?): Outcome {
        val arguments = listOf("list") + listOfNotNull(status?.let { "--status" }, status)
        val result = runPackagedCli(workspace, *arguments.toTypedArray())
        return if (result.exitCode == 0) Outcome.Report(result.stdout.trimEnd()) else Outcome.Failure(result.stderr)
    }
}
