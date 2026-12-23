package com.zegreatrob.tools.fingerprint

import org.gradle.api.GradleException

/** The one path for Fingerprint warnings, so fingerprintConfig.warningsAsErrors covers each of them. */
internal class FingerprintWarnings private constructor(val escalate: Boolean, private val log: (String) -> Unit) {
    private val reported = mutableListOf<String>()

    fun report(message: String) {
        log("WARNING: $message")
        reported += message
    }

    companion object {
        /** Returns the result of [work], or fails once it has reported everything when its warnings are errors. */
        fun <T> reporting(escalate: Boolean, log: (String) -> Unit, work: (FingerprintWarnings) -> T): T {
            val warnings = FingerprintWarnings(escalate, log)
            val result = work(warnings)
            if (escalate && warnings.reported.isNotEmpty()) {
                throw GradleException("Warnings escalated to errors because warningsAsErrors is enabled: ${warnings.reported.joinToString("; ")}")
            }
            return result
        }
    }
}
