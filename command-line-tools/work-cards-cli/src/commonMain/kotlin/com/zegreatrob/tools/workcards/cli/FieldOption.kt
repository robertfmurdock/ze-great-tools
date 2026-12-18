@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.zegreatrob.tools.workcards.WorkCardField
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

private const val FIELD_EXAMPLE = """{"name":"size","missing":"?","frontmatterKey":"size"}"""
private const val FIELD_GUIDE = "For a body field, use section and pattern together. Frontmatter example: $FIELD_EXAMPLE"

fun CliktCommand.fieldOption() = option(
    "--field",
    valueSourceKey = "fields",
    help = "Repeat for each field. $FIELD_GUIDE",
).convert("JSON") { text ->
    try {
        decodeField(text).toField()
    } catch (_: SerializationException) {
        fail("Expected a work card field as JSON. $FIELD_GUIDE")
    } catch (failure: IllegalArgumentException) {
        fail(failure.message.orEmpty())
    }
}.multiple()

private fun decodeField(text: String): FieldSetting {
    val field = Json.parseToJsonElement(text)
    if (field is JsonObject) {
        val keys = FieldSetting.serializer().descriptor.elementNames
        val unknown = field.keys.firstOrNull { it !in keys }
        require(unknown == null) { "Unknown field setting '$unknown'. $FIELD_GUIDE" }
    }
    return Json.decodeFromJsonElement(field)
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
