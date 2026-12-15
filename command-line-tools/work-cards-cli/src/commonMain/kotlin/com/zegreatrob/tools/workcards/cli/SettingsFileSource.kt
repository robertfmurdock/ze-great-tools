package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.Option
import com.github.ajalt.clikt.sources.ValueSource
import com.zegreatrob.tools.workcards.WorkspaceFile
import com.zegreatrob.tools.workcards.isFile
import com.zegreatrob.tools.workcards.readText
import com.zegreatrob.tools.workcards.resolve
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** Supplies each option missing from the command line from the same-named camel-case key in the workspace's `.work-cards` file. */
class SettingsFileSource(private val workspace: () -> WorkspaceFile) : ValueSource {
    private val settings: JsonObject? by lazy { readSettings(workspace().resolve(SETTINGS_FILE)) }

    override fun getValues(context: Context, option: Option): List<ValueSource.Invocation> {
        if (option.names.any { it in flagOnlyOptions }) return emptyList()
        return when (val value = settings?.get(option.settingsKey())) {
            null -> emptyList()
            is JsonArray -> value.map { ValueSource.Invocation.value(it.text()) }
            else -> ValueSource.Invocation.just(value.text())
        }
    }

    private fun Option.settingsKey() = valueSourceKey
        ?: ValueSource.name(this).replace(Regex("-[a-z]")) { it.value.last().uppercase() }

    private fun JsonElement.text() = (this as? JsonPrimitive)?.content ?: toString()
}

private fun readSettings(file: WorkspaceFile): JsonObject? = file.takeIf(WorkspaceFile::isFile)?.let {
    try {
        Json.parseToJsonElement(it.readText()).jsonObject
    } catch (failure: SerializationException) {
        throw CliktError("Failed to parse $SETTINGS_FILE: ${failure.message}", statusCode = 1)
    } catch (failure: IllegalArgumentException) {
        throw CliktError("Failed to parse $SETTINGS_FILE: ${failure.message}", statusCode = 1)
    }
}

const val SETTINGS_FILE = ".work-cards"
private val flagOnlyOptions = setOf("--workspace", "--install", "--force")
