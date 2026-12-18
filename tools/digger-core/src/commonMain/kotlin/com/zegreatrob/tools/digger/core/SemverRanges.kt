package com.zegreatrob.tools.digger.core

internal data class SemverCapture(val type: SemverType, val range: IntRange)

internal fun Regex.semverRanges(input: String) = semverCaptures(input).map { it.range }.filterNot(IntRange::isEmpty)

internal expect fun Regex.semverCaptures(input: String): List<SemverCapture>
