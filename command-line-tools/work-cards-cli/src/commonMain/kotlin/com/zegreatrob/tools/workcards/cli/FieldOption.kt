package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.zegreatrob.tools.workcards.WorkCardField
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

private const val FIELD_EXAMPLE = """{"name":"size","missing":"?","frontmatterKey":"size"}"""
private const val FIELD_GUIDE = "For a body field, use section and pattern together. Frontmatter example: $FIELD_EXAMPLE"

internal fun CliktCommand.rawFieldOption() = option(
    "--field",
    valueSourceKey = "fields",
    help = "Repeat for each field. $FIELD_GUIDE",
)

fun CliktCommand.fieldOption() = rawFieldOption().convert("JSON") { text ->
    try {
        decodeField(text)
    } catch (failure: IllegalArgumentException) {
        fail(failure.message.orEmpty())
    }
}.multiple()

internal fun decodeField(text: String) = decodeSetting(text, FieldSetting.serializer(), "field", FIELD_GUIDE).toField()

internal fun <T> decodeSetting(text: String, serializer: KSerializer<T>, kind: String, guide: String): T = try {
    val value = Json.parseToJsonElement(text)
    if (value is JsonObject) {
        val keys = serializer.descriptor.elementNames
        val unknown = value.keys.firstOrNull { it !in keys }
        require(unknown == null) { "Unknown $kind setting '$unknown'. $guide" }
    }
    Json.decodeFromJsonElement(serializer, value)
} catch (_: SerializationException) {
    throw IllegalArgumentException("Expected a work card $kind as JSON. $guide")
}

@Serializable
private data class FieldSetting(
    val name: String,
    val missing: String? = null,
    val section: String? = null,
    val pattern: String? = null,
    val frontmatterKey: String? = null,
) {
    fun toField() = WorkCardField.from(name, missing, section, pattern, frontmatterKey)
}
