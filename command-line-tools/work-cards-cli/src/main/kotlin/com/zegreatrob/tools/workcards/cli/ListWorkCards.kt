package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.file
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.WorkCardListStatus
import com.zegreatrob.tools.workcards.listWorkCards
import com.zegreatrob.tools.workcards.toText
import com.zegreatrob.tools.workcards.workCardFilter
import java.io.File

class ListWorkCards : CliktCommand(name = "list") {
    override fun help(context: Context) = "List work cards as Markdown with workspace-relative path links."

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by option(help = "Workspace root and location of $SETTINGS_FILE (default: current directory)")
        .file(mustExist = true, canBeFile = false)
        .default(File("."))
    private val status by option(help = "Cards to list: active, archived, or all")
        .choice("active", "archived", "all")
        .default("active")
    private val activeDirectory by option("--active-directory", help = "Workspace-relative directory of active cards")
        .default(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
    private val archivedDirectory by option("--archived-directory", help = "Workspace-relative directory of archived cards")
        .default(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)
    private val fields by fieldOption()
    private val filterField by option("--filter-field", help = "Configured field name to filter")
    private val filterValue by option("--filter-value", help = "Exact field value to match")

    override fun run() {
        val selection = WorkCardListStatus.valueOf(status.uppercase())
        try {
            echo(layout().listWorkCards(selection, fields, workCardFilter(filterField, filterValue)).toText(selection))
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }

    private fun layout() = WorkCardLayout(
        workspace.absoluteFile.normalize(),
        activeDirectory,
        archivedDirectory,
    )
}
