package com.zegreatrob.tools.fingerprint

import org.gradle.api.GradleException

/** The one path for Fingerprint warnings, so fingerprintConfig.warningsAsErrors covers each of them. */
internal class FingerprintWarnings(private val escalate: Boolean, private val log: (String) -> Unit) {
    private val reported = mutableListOf<String>()

    fun report(message: String) {
        log("WARNING: $message")
        reported += message
    }

    /** Call once the task has reported everything, so the failure follows every warning it logged. */
    fun failIfEscalated() {
        if (escalate && reported.isNotEmpty()) {
            throw GradleException("Warnings escalated to errors because warningsAsErrors is enabled: ${reported.joinToString("; ")}")
        }
    }
}
