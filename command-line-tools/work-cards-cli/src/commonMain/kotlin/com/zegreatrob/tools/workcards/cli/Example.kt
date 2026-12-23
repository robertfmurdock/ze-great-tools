package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.options.option
import com.zegreatrob.tools.workcards.workCardExample

class Example : WorkCardsCommand("example") {
    override fun help(context: Context) = "Print the workspace's example work card."

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by workspaceOption()
    private val format by formatOption()
    private val exampleFile by option(help = "Workspace-relative path to the example work card")

    override fun run() {
        try {
            val example = workCardExample(workspace, exampleFile)
            reportWarnings()
            echoMarkdown(example, format)
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }
}
