package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Outcome
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Settings
import com.zegreatrob.tools.workcards.TestWorkspace

class ListWorkCardsSettingsFileCliTest : ListWorkCardsCliTestSpec {
    override lateinit var workspace: TestWorkspace

    private lateinit var settings: Settings

    override fun configure(settings: Settings) {
        this.settings = settings
    }

    override fun list(status: String?): Outcome {
        workspace.writeSettingsFile(
            "activeDirectory" to settings.activeDirectory?.jsonString(),
            "archivedDirectory" to settings.archivedDirectory?.jsonString(),
            "status" to status?.jsonString(),
        )
        val result = runPackagedCli(workspace, "list")
        return if (result.exitCode == 0) Outcome.Report(result.stdout.trimEnd()) else Outcome.Failure(result.stderr)
    }
}
