package com.zegreatrob.tools.digger.core

internal actual fun Regex.semverRanges(input: String): List<IntRange> = buildList {
    val source = pattern
    val flags = "dgu" + (if (RegexOption.IGNORE_CASE in options) "i" else "") + (if (RegexOption.MULTILINE in options) "m" else "")
    val regex = js("new RegExp(source, flags)")
    var match: dynamic = regex.exec(input)
    while (match != null) {
        semverGroupNames.forEach { name ->
            val indices = match.indices.groups[name]
            if (indices != null && (indices[1] as Int) > (indices[0] as Int)) add((indices[0] as Int) until (indices[1] as Int))
        }
        if ((match[0] as String).isEmpty()) regex.lastIndex = input.nextRegexIndex(regex.lastIndex as Int)
        match = regex.exec(input)
    }
}

private fun String.nextRegexIndex(index: Int): Int {
    val surrogatePair = index + 1 < length && this[index].isHighSurrogate() && this[index + 1].isLowSurrogate()
    return index + if (surrogatePair) 2 else 1
}
