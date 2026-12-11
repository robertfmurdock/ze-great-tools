package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.file
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.suggestNextWorkCardId
import java.io.File

class NextWorkCard : CliktCommand(name = "next") {
    override fun help(context: Context) = "Suggest the next work card ID without reserving it."
    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }
    private val workspace by option(help = "Workspace root and location of $SETTINGS_FILE")
        .file(mustExist = true, canBeFile = false).default(File("."))
    private val prefix by option(help = "ASCII-letter card prefix").required()
    private val activeDirectory by option(help = "Workspace-relative directory of active cards")
        .default(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
    private val archivedDirectory by option(help = "Workspace-relative directory of archived cards")
        .default(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)

    override fun run() {
        try {
            echo(WorkCardLayout(workspace.absoluteFile.normalize(), activeDirectory, archivedDirectory).suggestNextWorkCardId(prefix))
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }
}
