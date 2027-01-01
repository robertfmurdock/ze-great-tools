package com.zegreatrob.tools.digger.json

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.conventions.CommitConventionDescriptions
import com.zegreatrob.tools.conventions.ConventionSetting
import com.zegreatrob.tools.conventions.sharedConventionFileNames
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.core.MessageDigger
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
@InternalToolsApi
data class DiggerConfig(
    @ConventionSetting(CommitConventionDescriptions.MAJOR)
    val majorRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.MINOR)
    val minorRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.PATCH)
    val patchRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.NONE)
    val noneRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.VERSION, requiredGroups = ["major", "minor", "patch", "none"])
    val versionRegex: String? = null,
    @ConventionSetting("Regex finding the story ID in commit messages; must declare a storyId group.", requiredGroups = ["storyId"])
    val storyIdRegex: String? = null,
    @ConventionSetting("Regex finding the ease score in commit messages; must declare an ease group.", requiredGroups = ["ease"])
    val easeRegex: String? = null,
    @ConventionSetting("Regex selecting which tags divide contributions.")
    val tagRegex: String? = null,
    @ConventionSetting("Label recorded on contribution data; defaults to the repository directory name.")
    val label: String? = null,
    @ConventionSetting(CommitConventionDescriptions.REVERT, requiredGroups = ["commitId"])
    val revertRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.VERSION_SCOPE)
    val versionRegexScope: String? = null,
    @ConventionSetting("Use only annotated release tags. By default lightweight tags also divide contributions.")
    val annotatedTagsOnly: Boolean? = null,
    @ConventionSetting("Require matching local and advertised release tags before reporting. Defaults to true.")
    val requireFreshTags: Boolean? = null,
    @ConventionSetting("Configured Git remote publishing releases. Required for verification with multiple remotes.")
    val tagRemote: String? = null,
    @ConventionSetting("Include the full commit IDs in each contribution, newest first.")
    val includeCommitIds: Boolean? = null,
    @ConventionSetting("Exact release tag for the release query. Omit for the current contribution.")
    val releaseTag: String? = null,
    @ConventionSetting("Fields for the release query: summary, authors or stories.")
    val releaseOnly: String? = null,
    @ConventionSetting("Treat warnings as errors and exit with a nonzero status.")
    val warningsAsErrors: Boolean? = null,
)

val diggerDefaultConfig = DiggerConfig(
    majorRegex = MessageDigger.Defaults.majorRegex.pattern,
    minorRegex = MessageDigger.Defaults.minorRegex.pattern,
    patchRegex = MessageDigger.Defaults.patchRegex.pattern,
    noneRegex = MessageDigger.Defaults.noneRegex.pattern,
    storyIdRegex = MessageDigger.Defaults.storyIdRegex.pattern,
    easeRegex = MessageDigger.Defaults.easeRegex.pattern,
    tagRegex = DiggerCore.Defaults.tagRegex.pattern,
    warningsAsErrors = false,
)

@InternalToolsApi
class ConventionFileException(message: String, cause: Throwable? = null) : Exception(message, cause)

private val conventionJson = Json { ignoreUnknownKeys = true }

fun loadDiggerConfig(readFile: (fileName: String) -> String?): DiggerConfig = listOfNotNull(
    readConfig(".digger", readFile),
    readConfig(".tagger", readFile)?.commitConventions(),
    readSharedConfig(readFile),
).fold(DiggerConfig()) { config, fallback -> config.orElse(fallback) }

@InternalToolsApi
fun String?.toConventionRegex(settingName: String, default: Regex): Regex = this?.toConventionRegex(settingName) ?: default

@InternalToolsApi
fun String.toConventionRegex(settingName: String): Regex = try {
    Regex(this)
} catch (exception: Throwable) {
    throw ConventionFileException("Invalid $settingName: ${exception.message}", exception)
}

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
    versionRegex = versionRegex,
    revertRegex = revertRegex,
    versionRegexScope = versionRegexScope,
)

fun DiggerConfig.orElse(fallback: DiggerConfig) = DiggerConfig(
    majorRegex = majorRegex ?: fallback.majorRegex,
    minorRegex = minorRegex ?: fallback.minorRegex,
    patchRegex = patchRegex ?: fallback.patchRegex,
    noneRegex = noneRegex ?: fallback.noneRegex,
    versionRegex = versionRegex ?: fallback.versionRegex,
    revertRegex = revertRegex ?: fallback.revertRegex,
    versionRegexScope = versionRegexScope ?: fallback.versionRegexScope,
    storyIdRegex = storyIdRegex ?: fallback.storyIdRegex,
    easeRegex = easeRegex ?: fallback.easeRegex,
    tagRegex = tagRegex ?: fallback.tagRegex,
    label = label ?: fallback.label,
    annotatedTagsOnly = annotatedTagsOnly ?: fallback.annotatedTagsOnly,
    requireFreshTags = requireFreshTags ?: fallback.requireFreshTags,
    tagRemote = tagRemote ?: fallback.tagRemote,
    includeCommitIds = includeCommitIds ?: fallback.includeCommitIds,
    releaseTag = releaseTag ?: fallback.releaseTag,
    releaseOnly = releaseOnly ?: fallback.releaseOnly,
    warningsAsErrors = warningsAsErrors ?: fallback.warningsAsErrors,
)
