package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.core.containsAllSemverGroups

data class VersionRegex(
    val none: Regex,
    val patch: Regex,
    val minor: Regex,
    val major: Regex,
    val unified: Regex?,
) {
    internal fun ignoringCase() = VersionRegex(
        none = none.ignoringCase(),
        patch = patch.ignoringCase(),
        minor = minor.ignoringCase(),
        major = major.ignoringCase(),
        unified = unified?.ignoringCase(),
    )

    object Defaults {
        val none = MessageDigger.Defaults.noneRegex
        val patch = MessageDigger.Defaults.patchRegex
        val minor = MessageDigger.Defaults.minorRegex
        val major = MessageDigger.Defaults.majorRegex
    }

    companion object {

        fun containsAllGroups(regexPattern: String) = regexPattern.containsAllSemverGroups()

        const val MISSING_GROUP_ERROR = "version regex must include groups named 'major', 'minor', 'patch', and 'none'."
    }
}

private fun Regex.ignoringCase() = Regex(pattern, options + RegexOption.IGNORE_CASE)
