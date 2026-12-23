package com.zegreatrob.tools.checks

import org.gradle.api.GradleException
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The one path for GitHub Checks warnings, so GRADLE_CHECKS_WARNINGS_AS_ERRORS covers each of them.
 * Warnings arise on the reporting thread and while finishing, so escalation fails the build at completion.
 */
internal class ChecksWarnings private constructor(private val escalate: Boolean, private val log: (String) -> Unit) {
    private val errors = CopyOnWriteArrayList<String>()

    val escalated get() = errors.isNotEmpty()

    fun report(message: String) {
        log("WARNING: $message")
        if (escalate) errors.add(message)
    }

    fun failIfEscalated() {
        if (escalated) {
            throw GradleException("Warnings are errors because $SETTING is enabled. Resolve the warnings above or set $SETTING to false.")
        }
    }

    companion object {
        private const val SETTING = "GRADLE_CHECKS_WARNINGS_AS_ERRORS"

        fun fromEnvironment(environment: Map<String, String>, log: (String) -> Unit) = ChecksWarnings(environment[SETTING].toBoolean(), log)
    }
}
