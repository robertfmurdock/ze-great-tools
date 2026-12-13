package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.file
import com.zegreatrob.tools.workcards.workCardExample
import java.io.File

class Example : CliktCommand(name = "example") {
    override fun help(context: Context) = "Print the workspace's example work card."

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by option(help = "Workspace root and location of $SETTINGS_FILE (default: current directory)")
        .file(mustExist = true, canBeFile = false)
        .default(File("."))
    private val exampleFile by option(help = "Workspace-relative path to the example work card")

    override fun run() {
        try {
            echo(workCardExample(workspace, exampleFile))
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }
}
