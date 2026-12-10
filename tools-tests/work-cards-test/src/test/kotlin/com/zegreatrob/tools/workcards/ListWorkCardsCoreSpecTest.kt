package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Outcome
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Settings
import java.io.File

class ListWorkCardsCoreSpecTest : ListWorkCardsTestSpec {
    override lateinit var workspace: File
    private lateinit var settings: Settings

    override fun configure(settings: Settings) {
        this.settings = settings
    }

    override fun list(status: String?): Outcome = try {
        val selection = WorkCardListStatus.valueOf((status ?: "active").uppercase())
        Outcome.Report(layout().listWorkCards(selection).toText(selection))
    } catch (failure: Exception) {
        Outcome.Failure(failure.message.orEmpty())
    }

    private fun layout() = WorkCardLayout(
        workspace,
        settings.activeDirectory ?: WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        settings.archivedDirectory ?: WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
    )
}
