package com.zegreatrob.tools.tagger.json

import kotlinx.serialization.json.Json

class ConventionFileException(message: String, cause: Throwable? = null) : Exception(message, cause)

val sharedConventionFileNames = listOf(".ze-great-tools", ".zegreattools", ".zgt")

private val conventionJson = Json { ignoreUnknownKeys = true }

fun loadConventionConfig(readFile: (fileName: String) -> String?): TaggerConfig = listOfNotNull(
    readConfig(".digger", readFile)?.commitConventions(),
    readSharedConfig(readFile),
).fold(TaggerConfig(), TaggerConfig::orElse)

fun TaggerConfig.orElse(fallback: TaggerConfig) = TaggerConfig(
    releaseBranch = releaseBranch ?: fallback.releaseBranch,
    implicitPatch = implicitPatch ?: fallback.implicitPatch,
    allowDetachedHead = allowDetachedHead ?: fallback.allowDetachedHead,
    forceSnapshot = forceSnapshot ?: fallback.forceSnapshot,
    majorRegex = majorRegex ?: fallback.majorRegex,
    minorRegex = minorRegex ?: fallback.minorRegex,
    patchRegex = patchRegex ?: fallback.patchRegex,
    noneRegex = noneRegex ?: fallback.noneRegex,
    versionRegex = versionRegex ?: fallback.versionRegex,
    userName = userName ?: fallback.userName,
    userEmail = userEmail ?: fallback.userEmail,
    warningsAsErrors = warningsAsErrors ?: fallback.warningsAsErrors,
)

private fun TaggerConfig.commitConventions() = TaggerConfig(
    majorRegex = majorRegex,
    minorRegex = minorRegex,
    patchRegex = patchRegex,
    noneRegex = noneRegex,
)

private fun readSharedConfig(readFile: (String) -> String?): TaggerConfig? {
    val found = sharedConventionFileNames.filter { readFile(it) != null }
    if (found.size > 1) {
        throw ConventionFileException("Found multiple shared convention files (${found.joinToString()}). Keep only one.")
    }
    return found.singleOrNull()?.let { readConfig(it, readFile) }
}

private fun readConfig(fileName: String, readFile: (String) -> String?): TaggerConfig? = readFile(fileName)?.let {
    try {
        conventionJson.decodeFromString<TaggerConfig>(it)
    } catch (exception: Exception) {
        throw ConventionFileException("Failed to parse $fileName file: ${exception.message}", exception)
    }
}
