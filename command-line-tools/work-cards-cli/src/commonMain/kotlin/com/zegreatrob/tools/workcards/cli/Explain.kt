@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.option
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.absoluteNormalized
import com.zegreatrob.tools.workcards.explainWorkCard

class Explain : CliktCommand(name = "explain") {
    override fun help(context: Context) = "Print a work card and local references. Use --format markdown for numbered source."

    private val cardId by argument("ID", help = "Work card ID, for example TOOL-65")

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by workspaceOption()
    private val activeDirectory by activeDirectoryOption()
    private val archivedDirectory by archivedDirectoryOption()

    private val section by option(help = "Show only the named heading and its subsections")
    private val format by formatOption()

    override fun run() {
        try {
            echo(layout().explainWorkCard(cardId, section, markdownRenderer(format)))
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }

    private fun layout() = WorkCardLayout(
        workspace = workspace.absoluteNormalized(),
        activeDirectory = activeDirectory,
        archivedDirectory = archivedDirectory,
    )
}
