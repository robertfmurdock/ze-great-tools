package com.zegreatrob.tools.fingerprint

import org.gradle.api.GradleException

/** The one path for Fingerprint warnings, so fingerprintConfig.warningsAsErrors covers each of them. */
internal class FingerprintWarnings(private val escalate: Boolean, private val log: (String) -> Unit) {
    private var reported = false

    fun report(message: String) {
        log("WARNING: $message")
        reported = true
    }

    /** Call once the task has reported everything, so the failure follows every warning it logged. */
    fun failIfEscalated() {
        if (escalate && reported) {
            throw GradleException("Warnings are errors because warningsAsErrors is enabled. Resolve the warnings above or set warningsAsErrors to false.")
        }
    }
}
