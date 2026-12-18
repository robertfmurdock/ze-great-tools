package com.zegreatrob.tools.digger.core

internal actual fun Regex.semverCaptures(input: String): List<SemverCapture> = buildList {
    val matcher = toPattern().matcher(input)
    while (matcher.find()) {
        semverGroups.forEach { (name, type) ->
            val start = matcher.start(name)
            val end = matcher.end(name)
            if (start >= 0) add(SemverCapture(type, start until end))
        }
    }
}
