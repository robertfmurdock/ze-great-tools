package com.zegreatrob.tools.digger.json

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DiggerConfig(
    val majorRegex: String? = null,
    val minorRegex: String? = null,
    val patchRegex: String? = null,
    val noneRegex: String? = null,
    val storyIdRegex: String? = null,
    val easeRegex: String? = null,
    val tagRegex: String? = null,
    val label: String? = null,
)

class ConventionFileException(message: String, cause: Throwable? = null) : Exception(message, cause)

private val sharedConventionFileNames = listOf(".ze-great-tools", ".zegreattools", ".zgt")

private val conventionJson = Json { ignoreUnknownKeys = true }

fun loadDiggerConfig(readFile: (fileName: String) -> String?): DiggerConfig = listOfNotNull(
    readConfig(".digger", readFile),
    readConfig(".tagger", readFile)?.commitConventions(),
    readSharedConfig(readFile),
).fold(DiggerConfig()) { config, fallback -> config.orElse(fallback) }

fun String?.toConventionRegex(settingName: String, default: Regex): Regex = this?.let { pattern ->
    try {
        Regex(pattern)
    } catch (exception: Throwable) {
        throw ConventionFileException("Invalid $settingName: ${exception.message}", exception)
    }
} ?: default

private fun readSharedConfig(readFile: (String) -> String?): DiggerConfig? {
    val found = sharedConventionFileNames.mapNotNull { name -> readFile(name)?.let { name to it } }
    if (found.size > 1) {
        throw ConventionFileException("Found multiple shared convention files (${found.joinToString { it.first }}). Keep only one.")
    }
    return found.singleOrNull()?.let { (name, contents) -> decodeConfig(name, contents) }
}

private fun readConfig(fileName: String, readFile: (String) -> String?): DiggerConfig? = readFile(fileName)
    ?.let { decodeConfig(fileName, it) }

private fun decodeConfig(fileName: String, contents: String): DiggerConfig = try {
    conventionJson.decodeFromString<DiggerConfig>(contents)
} catch (exception: Exception) {
    throw ConventionFileException("Failed to parse $fileName file: ${exception.message}", exception)
}

private fun DiggerConfig.commitConventions() = DiggerConfig(
    majorRegex = majorRegex,
    minorRegex = minorRegex,
    patchRegex = patchRegex,
    noneRegex = noneRegex,
)

fun DiggerConfig.orElse(fallback: DiggerConfig) = DiggerConfig(
    majorRegex = majorRegex ?: fallback.majorRegex,
    minorRegex = minorRegex ?: fallback.minorRegex,
    patchRegex = patchRegex ?: fallback.patchRegex,
    noneRegex = noneRegex ?: fallback.noneRegex,
    storyIdRegex = storyIdRegex ?: fallback.storyIdRegex,
    easeRegex = easeRegex ?: fallback.easeRegex,
    tagRegex = tagRegex ?: fallback.tagRegex,
    label = label ?: fallback.label,
)
