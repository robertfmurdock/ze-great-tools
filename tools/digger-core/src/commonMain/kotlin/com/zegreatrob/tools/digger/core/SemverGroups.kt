package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi

internal val semverGroups = listOf(
    "major" to SemverType.Major,
    "minor" to SemverType.Minor,
    "patch" to SemverType.Patch,
    "none" to SemverType.None,
)

@InternalToolsApi
fun String.containsAllSemverGroups() = semverGroups.all { (name, _) -> contains("?<$name>") }

internal fun Regex.highestSemverGroup(input: String): SemverType? = semverCaptures(input).maxOfOrNull { it.type }
