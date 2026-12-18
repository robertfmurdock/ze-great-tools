@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.optionalValue
import com.github.ajalt.clikt.parameters.types.boolean
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.conventions.ConventionTool
import com.zegreatrob.tools.conventions.SettingsFileException
import com.zegreatrob.tools.conventions.generateSettingsFile
import com.zegreatrob.tools.digger.json.diggerDefaultConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

private val defaultsJson = Json { encodeDefaults = true }

private val tool = ConventionTool.DIGGER

class GenerateSettingsFile : CliktCommand() {

    override fun help(context: Context) = "Generate a ${tool.fileName} convention file with Digger's default settings and a \$schema reference for editor validation. Without --file, prints to stdout."

    private val file by option(
        help = "Save settings to the specified file in the current directory. Use --file to save to ${tool.fileName}. --file='' is also supported.",
    ).optionalValue(tool.fileName)
    private val merge by option(
        help = "Merge with an existing file, preserving its values and other keys (such as Tagger settings), adding missing defaults, and updating a recognized \$schema reference.",
    ).boolean().optionalValue(true)

    override fun run() {
        val generated = generate()
        if (file == null) {
            echo(generated.contents)
        } else {
            generated.contents.writeToFile(generated.path)
            echo("Saved to ${generated.fileName}")
        }
    }

    private fun generate() = try {
        tool.generateSettingsFile(
            file = file,
            directory = "${currentContext.readEnvvar("PWD")}",
            defaults = defaultsJson.encodeToJsonElement(diggerDefaultConfig).jsonObject,
            merge = merge == true,
            version = Versions.diggerVersion,
            readFile = ::readFromFile,
        )
    } catch (exception: SettingsFileException) {
        throw CliktError(exception.message)
    }
}
