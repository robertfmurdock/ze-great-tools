package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.help
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.file
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.WorkCardLookup
import com.zegreatrob.tools.workcards.findWorkCard
import com.zegreatrob.tools.workcards.toText
import java.io.File

class Explain : CliktCommand(name = "explain") {
    override fun help(context: Context) = "Print a work card with numbered lines and its local references."

    private val cardId by argument("ID", help = "Work card ID, for example TOOL-65")
    private val workspace by option(help = "Workspace root (default: current directory)")
        .file(mustExist = true, canBeFile = false)
        .default(File("."))
    private val activeDirectory by option(help = "Workspace-relative directory of active cards")
        .default(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
    private val archivedDirectory by option(help = "Workspace-relative directory of archived cards")
        .default(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)
    private val idPrefix by option(help = "Canonical card ID prefix").default(WorkCardLayout.DEFAULT_ID_PREFIX)
    private val idAliases by option("--id-alias").help("Other accepted ID prefix; repeatable").multiple()
    private val guidance by option(help = "Text appended after the report")

    override fun run() = when (val lookup = layout().findWorkCard(cardId)) {
        is WorkCardLookup.Found -> echo(lookup.card.toText(guidance))
        is WorkCardLookup.Failure -> throw CliktError(lookup.message, statusCode = 1)
    }

    private fun layout() = WorkCardLayout(
        workspace = workspace.absoluteFile.normalize(),
        activeDirectory = activeDirectory,
        archivedDirectory = archivedDirectory,
        idPrefix = idPrefix,
        idAliases = idAliases.toSet(),
    )
}
