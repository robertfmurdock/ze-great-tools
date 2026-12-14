package com.zegreatrob.tools.workcards

internal actual fun fieldPattern(pattern: String) = try {
    if (pattern.startsWith("(?i)")) Regex(pattern.removePrefix("(?i)"), RegexOption.IGNORE_CASE) else Regex(pattern)
} catch (failure: Throwable) {
    throw IllegalArgumentException(failure.message, failure)
}
