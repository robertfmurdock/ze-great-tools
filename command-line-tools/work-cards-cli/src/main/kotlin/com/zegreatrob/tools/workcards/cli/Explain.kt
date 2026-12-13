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
import com.zegreatrob.tools.workcards.explainWorkCard
import java.io.File

class Explain : CliktCommand(name = "explain") {
    override fun help(context: Context) = "Print a work card with numbered lines and its local references."

    private val cardId by argument("ID", help = "Work card ID, for example TOOL-65")
    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by option(help = "Workspace root and location of $SETTINGS_FILE (default: current directory)")
        .file(mustExist = true, canBeFile = false)
        .default(File("."))
    private val activeDirectory by option(help = "Workspace-relative directory of active cards")
        .default(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
    private val archivedDirectory by option(help = "Workspace-relative directory of archived cards")
        .default(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)

    private val section by option(help = "Show only the named heading and its subsections")

    override fun run() {
        try {
            echo(layout().explainWorkCard(cardId, section))
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }

    private fun layout() = WorkCardLayout(
        workspace = workspace.absoluteFile.normalize(),
        activeDirectory = activeDirectory,
        archivedDirectory = archivedDirectory,
    )
}
