package com.zegreatrob.tools.digger.core

internal actual fun Regex.semverRanges(input: String) = findAll(input).flatMap { match ->
    semverGroupNames.mapNotNull { match.groups[it]?.range?.takeUnless(IntRange::isEmpty) }
}.toList()
