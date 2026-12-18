@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.conventions

import com.zegreatrob.tools.InternalToolsApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@InternalToolsApi
enum class ConventionTool(val displayName: String, val fileName: String, val schemaFileName: String) {
    TAGGER("Tagger", ".tagger", "tagger.schema.json"),
    DIGGER("Digger", ".digger", "digger.schema.json"),
}

@InternalToolsApi
const val SHARED_SCHEMA_FILE_NAME = "ze-great-tools.schema.json"

@InternalToolsApi
class SettingsFileException(message: String) : Exception(message)

private const val SCHEMA_KEY = "\$schema"
private const val RELEASES_URL = "https://github.com/robertfmurdock/ze-great-tools/releases"
private val sharedFileList = "${sharedConventionFileNames.dropLast(1).joinToString()}, or ${sharedConventionFileNames.last()}"
private val schemaFileNames = ConventionTool.entries.map { it.schemaFileName } + SHARED_SCHEMA_FILE_NAME
private val releaseVersion = Regex("\\d+\\.\\d+\\.\\d+")
private val pinnedReferences = listOf(
    Regex("^(https://github\\.com/robertfmurdock/ze-great-tools/releases/download/)\\d+\\.\\d+\\.\\d+(/[^/]+)$"),
    Regex("^(https://raw\\.githubusercontent\\.com/robertfmurdock/ze-great-tools/)\\d+\\.\\d+\\.\\d+(/schemas/[^/]+)$"),
)

@InternalToolsApi
data class GeneratedSettingsFile(val fileName: String, val path: String, val contents: String)

private val prettyJson = Json { prettyPrint = true }

@InternalToolsApi
fun ConventionTool.generateSettingsFile(
    file: String?,
    directory: String,
    defaults: JsonObject,
    merge: Boolean,
    version: String,
    readFile: (path: String) -> String?,
): GeneratedSettingsFile {
    val name = file.orEmpty().ifBlank { fileName }
    val path = "$directory/$name"
    val settings = settingsFile(name, defaults, readFile(path), merge, version)
    return GeneratedSettingsFile(name, path, prettyJson.encodeToString(JsonObject.serializer(), settings))
}

@InternalToolsApi
fun ConventionTool.settingsFile(
    fileName: String,
    defaults: JsonObject,
    existingContents: String?,
    merge: Boolean,
    version: String,
): JsonObject {
    val name = fileName.substringAfterLast('/')
    requireOwnOrSharedFile(name)
    val existing = existingContents?.ifBlank { null }
        ?.let { if (merge) parseSettings(name, it) else throw SettingsFileException("File already exists.") }
    val settings = (existing ?: JsonObject(emptyMap())).withMissingValuesFrom(defaults)
    val schemaFileName = schemaFileNameFor(name, settings, defaults)
    val reference = (existing?.get(SCHEMA_KEY) ?: JsonNull).updatedReference(schemaFileName, version)
    return JsonObject(mapOf(SCHEMA_KEY to reference) + settings)
}

private fun ConventionTool.requireOwnOrSharedFile(name: String) {
    val owner = ConventionTool.entries.find { it != this && it.fileName == name } ?: return
    throw SettingsFileException(
        "$name holds ${owner.displayName} settings; write $displayName settings to $fileName or a shared file ($sharedFileList).",
    )
}

private fun parseSettings(name: String, contents: String): JsonObject {
    val element = try {
        Json.parseToJsonElement(contents)
    } catch (exception: IllegalArgumentException) {
        throw SettingsFileException("Failed to parse $name file: ${exception.message}")
    }
    return element as? JsonObject ?: throw SettingsFileException("Failed to parse $name file: expected a JSON object.")
}

private fun JsonObject.withMissingValuesFrom(defaults: JsonObject) = JsonObject(
    filterKeys { it != SCHEMA_KEY } + defaults.filter { (key, _) -> get(key) == null || get(key) == JsonNull },
)

private fun ConventionTool.schemaFileNameFor(name: String, settings: JsonObject, defaults: JsonObject) = when {
    name == fileName -> schemaFileName
    name in sharedConventionFileNames -> SHARED_SCHEMA_FILE_NAME
    settings.keys.any { it !in defaults } -> SHARED_SCHEMA_FILE_NAME
    else -> schemaFileName
}

private fun JsonElement.updatedReference(schemaFileName: String, version: String): JsonElement = when {
    this == JsonNull -> JsonPrimitive(defaultReference(schemaFileName, version))

    this is JsonPrimitive && isString && content.substringAfterLast('/') in schemaFileNames ->
        JsonPrimitive(content.replaceAfterLast('/', schemaFileName, schemaFileName).pinnedTo(version))

    else -> this
}

private fun defaultReference(schemaFileName: String, version: String) = if (version.matches(releaseVersion)) {
    "$RELEASES_URL/download/$version/$schemaFileName"
} else {
    "$RELEASES_URL/latest/download/$schemaFileName"
}

private fun String.pinnedTo(version: String) = if (version.matches(releaseVersion)) {
    pinnedReferences.fold(this) { reference, pattern -> reference.replace(pattern) { "${it.groupValues[1]}$version${it.groupValues[2]}" } }
} else {
    this
}
