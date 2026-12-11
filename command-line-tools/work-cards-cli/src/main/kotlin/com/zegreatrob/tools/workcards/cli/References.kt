package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.file
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.WorkCardLookup
import com.zegreatrob.tools.workcards.findWorkCard
import com.zegreatrob.tools.workcards.incomingReferences
import java.io.File

class References : CliktCommand(name = "references") {
    override fun help(context: Context) = "Find incoming Markdown links to a work card."
    private val cardId by argument("ID", help = "Work card ID, for example TOOL-65")
    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }
    private val workspace by option(help = "Workspace root").file(mustExist = true, canBeFile = false).default(File("."))
    private val activeDirectory by option(help = "Workspace-relative directory of active cards")
        .default(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
    private val archivedDirectory by option(help = "Workspace-relative directory of archived cards")
        .default(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)

    override fun run() {
        val layout = WorkCardLayout(workspace.absoluteFile.normalize(), activeDirectory, archivedDirectory)
        when (val lookup = layout.findWorkCard(cardId)) {
            is WorkCardLookup.Found -> echo(layout.incomingReferences(lookup.card).toText())
            is WorkCardLookup.Failure -> throw CliktError(lookup.message, statusCode = 1)
        }
    }
}
