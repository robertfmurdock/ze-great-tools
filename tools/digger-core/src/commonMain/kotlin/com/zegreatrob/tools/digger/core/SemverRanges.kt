package com.zegreatrob.tools.digger.core

internal val semverGroupNames = semverGroups.map { it.first }

internal expect fun Regex.semverRanges(input: String): List<IntRange>
