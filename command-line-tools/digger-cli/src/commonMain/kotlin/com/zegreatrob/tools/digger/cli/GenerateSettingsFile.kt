package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.optionalValue
import com.github.ajalt.clikt.parameters.types.boolean
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.json.diggerDefaultConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

private const val DEFAULT_FILE_NAME = ".digger"

class GenerateSettingsFile : CliktCommand() {

    override fun help(context: Context) = "Generate a $DEFAULT_FILE_NAME convention file with Digger's default settings. Without --file, prints to stdout."

    private val file by option(
        help = "Save settings to the specified file in the current directory. Use --file to save to $DEFAULT_FILE_NAME. --file='' is also supported.",
    ).optionalValue(DEFAULT_FILE_NAME)
    private val merge by option(
        help = "Merge with an existing file, preserving its values and other keys (such as \$schema or Tagger settings) and adding missing defaults.",
    ).boolean()

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    override fun run() {
        val fileName = file.orEmpty().ifBlank { DEFAULT_FILE_NAME }
        val settingsFile = "${currentContext.readEnvvar("PWD")}/$fileName"
        val output = prettyJson.encodeToString(settings(fileName, existing = readFromFile(settingsFile)?.ifBlank { null }))
        if (file == null) {
            echo(output)
        } else {
            output.writeToFile(settingsFile)
            echo("Saved to $fileName")
        }
    }

    private fun settings(fileName: String, existing: String?): JsonObject {
        val defaults = prettyJson.encodeToJsonElement(diggerDefaultConfig).jsonObject
        return when {
            existing == null -> defaults
            merge == true -> parseSettings(fileName, existing).withMissingValuesFrom(defaults)
            else -> throw CliktError("File already exists.")
        }
    }
}

private fun parseSettings(fileName: String, contents: String): JsonObject = try {
    Json.parseToJsonElement(contents).jsonObject
} catch (exception: IllegalArgumentException) {
    throw CliktError("Failed to parse $fileName file: ${exception.message}")
}

private fun JsonObject.withMissingValuesFrom(defaults: JsonObject) = JsonObject(
    this + defaults.filter { (key, _) -> this[key] == null || this[key] == JsonNull },
)
