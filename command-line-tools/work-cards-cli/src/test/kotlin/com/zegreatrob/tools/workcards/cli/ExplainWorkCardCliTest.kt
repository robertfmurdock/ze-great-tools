package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.ExplainOutcome
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import java.io.File

class ExplainWorkCardCliTest : ExplainWorkCardTestSpec {
    override lateinit var workspace: File
    private lateinit var options: List<String>

    override fun configure(settings: WorkCardSettings) {
        options = listOfNotNull(
            settings.activeDirectory?.let { listOf("--active-directory", it) },
            settings.archivedDirectory?.let { listOf("--archived-directory", it) },
            settings.idPrefix?.let { listOf("--id-prefix", it) },
            settings.guidance?.let { listOf("--guidance", it) },
        ).flatten() + settings.idAliases.flatMap { listOf("--id-alias", it) }
    }

    override fun explain(cardId: String): ExplainOutcome {
        val run = runPackagedCli(workspace, "explain", cardId, *options.toTypedArray())
        return if (run.exitCode == 0) {
            ExplainOutcome.Report(run.stdout.removeSuffix("\n"))
        } else {
            ExplainOutcome.Failure(run.stderr)
        }
    }
}
