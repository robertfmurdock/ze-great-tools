package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.IncomingReferencesTestSpec
import java.io.File

class IncomingReferencesCliTest : IncomingReferencesTestSpec {
    override lateinit var workspace: File
    private lateinit var active: String
    private lateinit var archived: String
    override fun configure(active: String, archived: String) {
        this.active = active
        this.archived = archived
    }
    override fun references(id: String): IncomingReferencesTestSpec.Outcome {
        val run = runPackagedCli(workspace, "references", id, "--active-directory", active, "--archived-directory", archived)
        return if (run.exitCode == 0) {
            IncomingReferencesTestSpec.Outcome.Report(run.stdout.trimEnd())
        } else {
            IncomingReferencesTestSpec.Outcome.Failure(run.stderr)
        }
    }
}
