package com.zegreatrob.tools.workcards.cli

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
import com.zegreatrob.tools.workcards.sortedWorkCards
import com.zegreatrob.tools.workcards.toText
import com.zegreatrob.tools.workcards.workCardFilter
import com.zegreatrob.tools.workcards.workCardLimit

class ListWorkCards internal constructor(private val acceptCompletionSetting: Boolean) : WorkCardsCommand("list") {
    constructor() : this(acceptCompletionSetting = true)

    override fun help(context: Context) = "List work cards as Markdown with workspace-relative path links."

    private val settings = SettingsFileSource(groupedKeys = setOf("sort", "completion", "direction")) { workspace }

    init {
        context { valueSources(settings) }
    }

    private val workspace by workspaceOption()
    private val status by option(help = "Cards to list (default: active)")
        .choice("active", "archived", "all")
        .default("active")
    private val activeDirectory by activeDirectoryOption()
    private val archivedDirectory by archivedDirectoryOption()
    private val fields by fieldOption()
    private val format by formatOption()
    private val limit by option("--limit", help = "Show the first N matches after sorting. Use all for every match (default).")
    private val sort by option("--sort", help = "Order by id (default), created, entered or field:NAME (UTC). Unknown dates last.")
    private val completion by option("--completion", help = "Deprecated archive order. Use --sort=entered or --sort=field:NAME.")
    private val direction by option("--direction", help = "Date order: newest (default) or oldest")
    private val filterField by option("--filter-field", help = "Configured field name to filter")
    private val filterValue by option("--filter-value", help = "Exact field value or decimal threshold")
    private val filterOperator by option("--filter-operator", help = "Numeric comparison: lt, lte, gt or gte")

    override fun run() {
        val selection = WorkCardListStatus.valueOf(status.uppercase())
        try {
            require(acceptCompletionSetting || "completion" !in settings) {
                "Replace completion in .work-cards with sort. Use entered instead of git, or keep field:NAME."
            }
            val maximum = workCardLimit(limit)
            val options = OrderOptions(sort, completion, direction).withDefaults(
                OrderOptions(settings["sort"], settings["completion"], settings["direction"]),
            )
            val cards = layout().sortedWorkCards(
                selection,
                options.sort,
                fields,
                workCardFilter(filterField, filterValue, filterOperator),
                options.direction,
                options.completion,
                warn = ::warn,
            )
            reportWarnings()
            val render = markdownRenderer(format)
            val source = cards.toText(selection, linkPaths = render == null || terminal.terminalInfo.ansiHyperLinks, limit = maximum)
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

private data class OrderOptions(val sort: String?, val completion: String?, val direction: String?) {
    fun withDefaults(defaults: OrderOptions): OrderOptions {
        val selector = if (sort == null && completion == null) defaults else this
        val defaultDirection = if (sort == "id") null else defaults.direction
        return selector.copy(direction = direction ?: defaultDirection)
    }
}
