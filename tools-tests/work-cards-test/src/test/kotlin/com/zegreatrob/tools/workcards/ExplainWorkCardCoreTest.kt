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

    override fun explain(cardId: String): ExplainOutcome = when (val lookup = layout().findWorkCard(cardId)) {
        is WorkCardLookup.Found -> ExplainOutcome.Report(lookup.card.toText(settings.guidance))
        is WorkCardLookup.Failure -> ExplainOutcome.Failure(lookup.message)
    }

    private fun layout() = WorkCardLayout(
        workspace = workspace,
        activeDirectory = settings.activeDirectory ?: WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        archivedDirectory = settings.archivedDirectory ?: WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
        idPrefix = settings.idPrefix ?: WorkCardLayout.DEFAULT_ID_PREFIX,
        idAliases = settings.idAliases.toSet(),
    )
}
