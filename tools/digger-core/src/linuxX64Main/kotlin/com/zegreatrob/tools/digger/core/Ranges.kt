package com.zegreatrob.tools.digger.core

// Native findAll skips the footer following a co-author in conventional commit messages.
internal actual fun Regex.semverCaptures(input: String): List<SemverCapture> = buildList {
    var index = 0
    while (index <= input.length) {
        val match = matchAt(input, index)
        if (match == null) {
            index++
            continue
        }
        semverGroups.forEach { (name, type) ->
            match.groups[name]?.let { add(SemverCapture(type, it.range)) }
        }
        index = maxOf(index + 1, match.range.last + 1)
    }
}
