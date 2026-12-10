package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.zegreatrob.tools.workcards.WorkCardField
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

fun CliktCommand.fieldOption() = option(
    "--field",
    valueSourceKey = "fields",
    help = "Field to report, as JSON: {\"name\", \"missing\", and \"frontmatterKey\" or \"section\" and \"pattern\"}. Repeatable.",
).convert("JSON") { text ->
    try {
        Json.decodeFromString<FieldSetting>(text).toField()
    } catch (failure: SerializationException) {
        fail(failure.message.orEmpty())
    } catch (failure: IllegalArgumentException) {
        fail(failure.message.orEmpty())
    }
}.multiple()

@Serializable
private data class FieldSetting(
    val name: String,
    val missing: String,
    val section: String? = null,
    val pattern: String? = null,
    val frontmatterKey: String? = null,
) {
    fun toField() = WorkCardField.from(name, missing, section, pattern, frontmatterKey)
}
