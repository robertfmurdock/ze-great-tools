package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.ExplainOutcome
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import java.io.File

class ExplainWorkCardCoreTest : ExplainWorkCardTestSpec {
    override lateinit var workspace: File
    private lateinit var settings: WorkCardSettings

    override fun configure(settings: WorkCardSettings) {
        this.settings = settings
    }

    override fun explain(cardId: String): ExplainOutcome = try {
        ExplainOutcome.Report(layout().explainWorkCard(cardId, settings.section))
    } catch (failure: IllegalArgumentException) {
        ExplainOutcome.Failure(failure.message.orEmpty())
    }

    private fun layout() = WorkCardLayout(
        workspace = workspace,
        activeDirectory = settings.activeDirectory ?: WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        archivedDirectory = settings.archivedDirectory ?: WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
    )
}
