package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.ExplainOutcome
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import com.zegreatrob.tools.workcards.TestWorkspace

class ExplainWorkCardSettingsFileCliTest : ExplainWorkCardTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun configure(settings: WorkCardSettings) {
        workspace.writeSettingsFile(
            "section" to settings.section?.jsonString(),
            "activeDirectory" to settings.activeDirectory?.jsonString(),
            "archivedDirectory" to settings.archivedDirectory?.jsonString(),
        )
    }

    override fun explain(cardId: String): ExplainOutcome {
        val run = runPackagedCli(workspace, "explain", cardId)
        return if (run.exitCode == 0) {
            ExplainOutcome.Report(run.stdout.removeSuffix("\n"))
        } else {
            ExplainOutcome.Failure(run.stderr)
        }
    }
}
