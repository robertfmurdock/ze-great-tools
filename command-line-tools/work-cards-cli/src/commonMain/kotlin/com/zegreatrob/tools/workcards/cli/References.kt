@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.WorkCardLookup
import com.zegreatrob.tools.workcards.absoluteNormalized
import com.zegreatrob.tools.workcards.findWorkCard
import com.zegreatrob.tools.workcards.incomingReferences

class References : CliktCommand(name = "references") {
    override fun help(context: Context) = "Find incoming Markdown links to a work card."

    private val cardId by argument("ID", help = "Work card ID, for example TOOL-65")

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by workspaceOption()
    private val activeDirectory by activeDirectoryOption()
    private val archivedDirectory by archivedDirectoryOption()

    override fun run() {
        val layout = WorkCardLayout(workspace.absoluteNormalized(), activeDirectory, archivedDirectory)
        when (val lookup = layout.findWorkCard(cardId)) {
            is WorkCardLookup.Found -> echo(layout.incomingReferences(lookup.card).toText())
            is WorkCardLookup.Failure -> throw CliktError(lookup.message, statusCode = 1)
        }
    }
}
