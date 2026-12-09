package com.zegreatrob.tools.digger.core

class CommitSubjectClassifier(
    major: Regex,
    minor: Regex,
    patch: Regex,
    none: Regex,
    unified: Regex?,
) {
    internal val individualPatterns = listOf(
        SemverType.Major to major,
        SemverType.Minor to minor,
        SemverType.Patch to patch,
        SemverType.None to none,
    ).map { (type, regex) -> type to regex.ignoringCase() }

    private val unifiedPattern = unified?.ignoringCase()

    fun classify(message: String): SemverType? {
        val subject = message.lineSequence().firstOrNull()?.trim().orEmpty()
        return if (unifiedPattern != null) {
            unifiedPattern.highestSemverGroup(subject)
        } else {
            individualPatterns.firstOrNull { (_, regex) -> regex.containsMatchIn(subject) }?.first
        }
    }
}

private fun Regex.ignoringCase() = Regex(pattern, options + RegexOption.IGNORE_CASE)
