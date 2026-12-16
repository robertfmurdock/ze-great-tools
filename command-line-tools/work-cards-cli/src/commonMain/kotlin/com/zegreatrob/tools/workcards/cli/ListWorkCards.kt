package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.WorkCardListStatus
import com.zegreatrob.tools.workcards.absoluteNormalized
import com.zegreatrob.tools.workcards.listWorkCards
import com.zegreatrob.tools.workcards.toText
import com.zegreatrob.tools.workcards.workCardFilter

class ListWorkCards : CliktCommand(name = "list") {
    override fun help(context: Context) = "List work cards as Markdown with workspace-relative path links."

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by workspaceOption()
    private val status by option(help = "Cards to list (default: active)")
        .choice("active", "archived", "all")
        .default("active")
    private val activeDirectory by activeDirectoryOption()
    private val archivedDirectory by archivedDirectoryOption()
    private val fields by fieldOption()
    private val format by formatOption()
    private val completion by option("--completion", help = "Order by git archive time or field:NAME (UTC). Unknown last.")
    private val direction by option("--direction", help = "Completion order: newest (default) or oldest")
    private val filterField by option("--filter-field", help = "Configured field name to filter")
    private val filterValue by option("--filter-value", help = "Exact field value or decimal threshold")
    private val filterOperator by option("--filter-operator", help = "Numeric comparison: lt, lte, gt or gte")

    override fun run() {
        val selection = WorkCardListStatus.valueOf(status.uppercase())
        try {
            val cards = layout().listWorkCards(selection, fields, workCardFilter(filterField, filterValue, filterOperator), completion, direction)
            val render = markdownRenderer(format)
            val source = cards.toText(selection, linkPaths = render == null || terminal.terminalInfo.ansiHyperLinks)
            echo(render?.invoke(source) ?: source)
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }

    private fun layout() = WorkCardLayout(
        workspace.absoluteNormalized(),
        activeDirectory,
        archivedDirectory,
    )
}
