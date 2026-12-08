package com.zegreatrob.tools.conventions.schema

import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.tagger.json.runtimeDefaultConfig
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private const val DRAFT_2019_09 = "https://json-schema.org/draft/2019-09/schema"
private const val TAGGER_SCHEMA = "tagger.schema.json"
private const val DIGGER_SCHEMA = "digger.schema.json"

private const val SAME_FILE_REFERENCE = ""

fun conventionSchemas(): Map<String, JsonObject> {
    val tagger = settingSchemas(TaggerConfig.serializer(), runtimeDefaultConfig)
    val digger = settingSchemas(DiggerConfig.serializer(), diggerDefaultConfig)
    tagger.requireAgreementWith(digger)
    return mapOf(
        TAGGER_SCHEMA to fileSchema(".tagger", "Tagger settings.", listOf(SAME_FILE_REFERENCE), tagger),
        DIGGER_SCHEMA to fileSchema(".digger", "Digger settings.", listOf(SAME_FILE_REFERENCE), digger),
        "ze-great-tools.schema.json" to fileSchema(
            title = ".ze-great-tools",
            description = "Settings shared by Tagger and Digger (.ze-great-tools, .zegreattools, or .zgt).",
            toolSchemas = listOf(TAGGER_SCHEMA, DIGGER_SCHEMA),
        ),
    )
}

private val diggerDefaultConfig = DiggerConfig(
    majorRegex = MessageDigger.Defaults.majorRegex.pattern,
    minorRegex = MessageDigger.Defaults.minorRegex.pattern,
    patchRegex = MessageDigger.Defaults.patchRegex.pattern,
    noneRegex = MessageDigger.Defaults.noneRegex.pattern,
    storyIdRegex = MessageDigger.Defaults.storyIdRegex.pattern,
    easeRegex = MessageDigger.Defaults.easeRegex.pattern,
    tagRegex = DiggerCore.Defaults.tagRegex.pattern,
)

private val defaultsJson = Json {
    encodeDefaults = true
    explicitNulls = false
}

private fun <T> settingSchemas(serializer: KSerializer<T>, defaults: T): Map<String, JsonObject> {
    val encodedDefaults = defaultsJson.encodeToJsonElement(serializer, defaults).jsonObject
    return serializer.descriptor.settings().associate { setting -> setting.name to setting.schema(encodedDefaults[setting.name]) }
}

internal fun Map<String, JsonObject>.requireAgreementWith(other: Map<String, JsonObject>) = other.forEach { (name, schema) ->
    val existing = this[name]
    if (existing != null && existing != schema) {
        error("Setting '$name' is described differently by each tool: $existing vs $schema")
    }
}

private fun fileSchema(
    title: String,
    description: String,
    toolSchemas: List<String>,
    settings: Map<String, JsonObject>? = null,
) = buildJsonObject {
    put("\$schema", DRAFT_2019_09)
    put("title", title)
    put("description", description)
    settings?.let { put("\$defs", toolDefinitions(it)) }
    put("type", "object")
    put("properties", buildJsonObject { put("\$schema", schemaReferenceProperty) })
    put("allOf", toolReferences(toolSchemas))
    put("unevaluatedProperties", false)
}

private fun toolReferences(toolSchemas: List<String>) = buildJsonArray {
    toolSchemas.forEach { schema ->
        addJsonObject { put("\$ref", "$schema#/\$defs/settings") }
        addJsonObject { put("\$ref", "$schema#/\$defs/settingNames") }
    }
}

// A failing subschema discards the properties it evaluated, so names are marked evaluated separately;
// otherwise one invalid value would also report every other setting as unknown.
private fun toolDefinitions(settings: Map<String, JsonObject>) = buildJsonObject {
    put("settings", objectWithProperties(JsonObject(settings)))
    put("settingNames", objectWithProperties(JsonObject(settings.mapValues { JsonPrimitive(true) })))
}

private fun objectWithProperties(properties: JsonObject) = buildJsonObject {
    put("type", "object")
    put("properties", properties)
}

private val schemaReferenceProperty = buildJsonObject {
    put("description", "URI of the JSON schema describing this file.")
    put("type", "string")
}
