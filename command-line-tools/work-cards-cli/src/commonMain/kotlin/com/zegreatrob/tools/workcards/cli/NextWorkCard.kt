@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.absoluteNormalized
import com.zegreatrob.tools.workcards.suggestNextWorkCardId

class NextWorkCard : CliktCommand(name = "next") {
    override fun help(context: Context) = "Suggest the next work card ID without reserving it."

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by workspaceOption()
    private val prefix by option(help = "Card prefix of ASCII letters, for example TOOL").required()
    private val activeDirectory by activeDirectoryOption()
    private val archivedDirectory by archivedDirectoryOption()

    override fun run() {
        try {
            echo(WorkCardLayout(workspace.absoluteNormalized(), activeDirectory, archivedDirectory).suggestNextWorkCardId(prefix))
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }
}
