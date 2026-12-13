package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import java.io.File

fun File.writeSettingsFile(vararg entries: Pair<String, String?>) = resolve(".work-cards").writeText(
    entries.filter { it.second != null }
        .joinToString(",\n", "{\n", "\n}") { (key, json) -> "  ${key.jsonString()}: $json" },
)

fun Field.toJson() = listOfNotNull(
    "name" to name,
    missing?.let { "missing" to it },
    section?.let { "section" to it },
    pattern?.let { "pattern" to it },
    frontmatterKey?.let { "frontmatterKey" to it },
).joinToString(", ", "{", "}") { (key, value) -> "${key.jsonString()}: ${value.jsonString()}" }

fun String.jsonString() = "\"" + replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
