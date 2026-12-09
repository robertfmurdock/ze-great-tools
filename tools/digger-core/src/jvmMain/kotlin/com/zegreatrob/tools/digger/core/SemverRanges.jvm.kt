package com.zegreatrob.tools.digger.core

internal actual fun Regex.semverRanges(input: String): List<IntRange> = buildList {
    val matcher = toPattern().matcher(input)
    while (matcher.find()) {
        semverGroupNames.forEach { name ->
            val start = matcher.start(name)
            val end = matcher.end(name)
            if (start >= 0 && end > start) add(start until end)
        }
    }
}
