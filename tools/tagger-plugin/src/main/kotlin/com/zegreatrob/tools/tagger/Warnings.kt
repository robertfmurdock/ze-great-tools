package com.zegreatrob.tools.tagger

import org.gradle.api.logging.Logger

/** The one place that decides where a Tagger task's warnings go. */
internal fun Logger.reportWarning(line: String) {
    // Quiet runs hide warn. Error is the level Gradle sends to stderr, which keeps stdout for the result.
    if (isWarnEnabled) warn(line) else error(line)
}
