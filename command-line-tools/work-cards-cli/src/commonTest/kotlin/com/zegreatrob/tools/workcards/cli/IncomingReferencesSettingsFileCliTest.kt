package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.IncomingReferencesTestSpec
import com.zegreatrob.tools.workcards.TestWorkspace

class IncomingReferencesSettingsFileCliTest : IncomingReferencesTestSpec {
    override lateinit var workspace: TestWorkspace
    override fun configure(active: String, archived: String) {
        workspace.writeSettingsFile("activeDirectory" to active.jsonString(), "archivedDirectory" to archived.jsonString())
    }
    override fun references(id: String): IncomingReferencesTestSpec.Outcome {
        val run = runPackagedCli(workspace, "references", id)
        return if (run.exitCode == 0) {
            IncomingReferencesTestSpec.Outcome.Report(run.stdout.trimEnd())
        } else {
            IncomingReferencesTestSpec.Outcome.Failure(run.stderr)
        }
    }
}
