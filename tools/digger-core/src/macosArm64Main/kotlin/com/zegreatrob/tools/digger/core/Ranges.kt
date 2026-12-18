@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zegreatrob.tools.digger.core

import kotlinx.cinterop.useContents
import platform.Foundation.NSMakeRange
import platform.Foundation.NSNotFound
import platform.Foundation.NSRegularExpression
import platform.Foundation.NSRegularExpressionAnchorsMatchLines
import platform.Foundation.NSRegularExpressionCaseInsensitive
import platform.Foundation.NSTextCheckingResult
import platform.Foundation.matchesInString
import platform.Foundation.rangeWithName

// Kotlin/Native misses a breaking footer after a co-author in the conventional commit pattern.
internal actual fun Regex.semverCaptures(input: String): List<SemverCapture> {
    val flags = if (RegexOption.MULTILINE in options) NSRegularExpressionAnchorsMatchLines else 0uL
    val regex = NSRegularExpression(pattern, flags or NSRegularExpressionCaseInsensitive, null)
    return regex.matchesInString(input, 0u, NSMakeRange(0u, input.length.toULong())).flatMap { match ->
        semverGroups.mapNotNull { (name, type) ->
            (match as NSTextCheckingResult).rangeWithName(name).useContents {
                if (location == NSNotFound.toULong()) null else SemverCapture(type, location.toInt() until (location + length).toInt())
            }
        }
    }
}
