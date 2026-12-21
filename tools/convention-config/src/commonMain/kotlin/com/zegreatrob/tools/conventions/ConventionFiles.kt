package com.zegreatrob.tools.conventions

import com.zegreatrob.tools.InternalToolsApi

/** Aliases for the one convention file shared by every tool; more than one present is an error. */
@InternalToolsApi
val sharedConventionFileNames = listOf(".ze-great-tools", ".zegreattools", ".zgt")

/** Descriptions of the commit-message patterns every tool reads, shared so each file documents them identically. */
@InternalToolsApi
object CommitConventionDescriptions {
    const val MAJOR = "Regex matching commit subjects that trigger a major version bump."
    const val REVERT = "Optional multiline regex matching a revert message with the full target ID in group commitId. Disabled by default."
    const val VERSION_SCOPE =
        "Input to versionRegex: subject (default) or fullMessage. Full-message matching requires versionRegex."
    const val MINOR = "Regex matching commit subjects that trigger a minor version bump."
    const val PATCH = "Regex matching commit subjects that trigger a patch version bump."
    const val NONE = "Regex matching commit subjects that do not change the version."
    const val VERSION = "One regex with named groups major, minor, patch, and none; overrides the individual version patterns."
}
