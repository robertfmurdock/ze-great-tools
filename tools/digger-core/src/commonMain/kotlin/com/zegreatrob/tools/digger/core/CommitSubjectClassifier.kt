package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
class CommitSubjectClassifier(
    major: Regex,
    minor: Regex,
    patch: Regex,
    none: Regex,
    unified: Regex?,
    versionRegexScope: String? = null,
) {
    internal val individualPatterns = listOf(
        SemverType.Major to major,
        SemverType.Minor to minor,
        SemverType.Patch to patch,
        SemverType.None to none,
    ).map { (type, regex) -> type to regex.ignoringCase() }

    internal val unifiedPattern = unified?.ignoringCase()

    internal val matchFullMessage = when (versionRegexScope) {
        null, "subject" -> false

        "fullMessage" -> {
            require(unified != null) { "versionRegexScope fullMessage requires versionRegex." }
            true
        }

        else -> throw IllegalArgumentException("versionRegexScope must be subject or fullMessage.")
    }

    fun classify(message: String): SemverType? {
        val input = if (matchFullMessage) message else message.lineSequence().firstOrNull()?.trim().orEmpty()
        return if (unifiedPattern != null) {
            unifiedPattern.highestSemverGroup(input)
        } else {
            individualPatterns.firstOrNull { (_, regex) -> regex.containsMatchIn(input) }?.first
        }
    }
}

private fun Regex.ignoringCase() = Regex(pattern, options + RegexOption.IGNORE_CASE)
