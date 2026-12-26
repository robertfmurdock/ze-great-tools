package com.zegreatrob.tools.tagger.json

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.conventions.sharedConventionFileNames
import kotlinx.serialization.json.Json

@InternalToolsApi
class ConventionFileException(message: String, cause: Throwable? = null) : Exception(message, cause)

private val conventionJson = Json { ignoreUnknownKeys = true }

fun loadConventionConfig(readFile: (fileName: String) -> String?): TaggerConfig = listOfNotNull(
    readConfig(".digger", readFile)?.commitConventions(),
    readSharedConfig(readFile),
).fold(TaggerConfig(), TaggerConfig::orElse)

fun TaggerConfig.orElse(fallback: TaggerConfig) = TaggerConfig(
    pushScope = pushScope ?: fallback.pushScope,
    failOnTagConflict = failOnTagConflict ?: fallback.failOnTagConflict,
    provenance = provenance ?: fallback.provenance,
    provenanceFile = provenanceFile ?: fallback.provenanceFile,
    releaseBranch = releaseBranch ?: fallback.releaseBranch,
    implicitPatch = implicitPatch ?: fallback.implicitPatch,
    allowDetachedHead = allowDetachedHead ?: fallback.allowDetachedHead,
    forceSnapshot = forceSnapshot ?: fallback.forceSnapshot,
    majorRegex = majorRegex ?: fallback.majorRegex,
    minorRegex = minorRegex ?: fallback.minorRegex,
    patchRegex = patchRegex ?: fallback.patchRegex,
    noneRegex = noneRegex ?: fallback.noneRegex,
    versionRegex = versionRegex ?: fallback.versionRegex,
    revertRegex = revertRegex ?: fallback.revertRegex,
    versionRegexScope = versionRegexScope ?: fallback.versionRegexScope,
    userName = userName ?: fallback.userName,
    userEmail = userEmail ?: fallback.userEmail,
    warningsAsErrors = warningsAsErrors ?: fallback.warningsAsErrors,
)

private fun TaggerConfig.commitConventions() = TaggerConfig(
    majorRegex = majorRegex,
    minorRegex = minorRegex,
    patchRegex = patchRegex,
    noneRegex = noneRegex,
    versionRegex = versionRegex,
    revertRegex = revertRegex,
    versionRegexScope = versionRegexScope,
)

private fun readSharedConfig(readFile: (String) -> String?): TaggerConfig? {
    val found = sharedConventionFileNames.mapNotNull { name -> readFile(name)?.let { name to it } }
    if (found.size > 1) {
        throw ConventionFileException("Found multiple shared convention files (${found.joinToString { it.first }}). Keep only one.")
    }
    return found.singleOrNull()?.let { (name, contents) -> decodeConfig(name, contents) }
}

private fun readConfig(fileName: String, readFile: (String) -> String?): TaggerConfig? = readFile(fileName)
    ?.let { decodeConfig(fileName, it) }

private fun decodeConfig(fileName: String, contents: String): TaggerConfig = try {
    conventionJson.decodeFromString<TaggerConfig>(contents)
} catch (exception: Exception) {
    throw ConventionFileException("Failed to parse $fileName file: ${exception.message}", exception)
}
