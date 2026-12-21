package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.digger.core.CommitSubjectClassifier
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.core.containsAllSemverGroups

@InternalToolsApi
data class VersionRegex(
    val none: Regex,
    val patch: Regex,
    val minor: Regex,
    val major: Regex,
    val unified: Regex?,
    val versionRegexScope: String? = null,
    val revertRegex: Regex? = null,
) {
    internal val classifier = CommitSubjectClassifier(major, minor, patch, none, unified, versionRegexScope)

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
