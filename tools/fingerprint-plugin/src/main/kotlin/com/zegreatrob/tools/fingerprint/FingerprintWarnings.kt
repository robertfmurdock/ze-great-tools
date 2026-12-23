package com.zegreatrob.tools.fingerprint

import org.gradle.api.GradleException
import org.gradle.api.logging.Logger

/** The one path for Fingerprint warnings, so fingerprintConfig.warningsAsErrors covers each of them. */
internal class FingerprintWarnings private constructor(val escalate: Boolean, private val logger: Logger) {
    private val reported = mutableListOf<String>()

    fun report(message: String) {
        val line = "WARNING: $message"
        // Quiet runs hide warn. Error is the level Gradle sends to stderr, which keeps stdout for the result.
        if (logger.isWarnEnabled) logger.warn(line) else logger.error(line)
        reported += message
    }

    companion object {
        /** Returns the result of [work], or fails once it has reported everything when its warnings are errors. */
        fun <T> reporting(escalate: Boolean, logger: Logger, work: (FingerprintWarnings) -> T): T {
            val warnings = FingerprintWarnings(escalate, logger)
            val result = work(warnings)
            if (escalate && warnings.reported.isNotEmpty()) {
                throw GradleException("Warnings escalated to errors because warningsAsErrors is enabled: ${warnings.reported.joinToString("; ")}")
            }
            return result
        }
    }
}
