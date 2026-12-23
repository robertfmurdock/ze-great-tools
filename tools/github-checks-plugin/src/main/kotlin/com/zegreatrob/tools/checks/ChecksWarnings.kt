package com.zegreatrob.tools.checks

import org.gradle.api.GradleException
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The one path for GitHub Checks warnings, so GRADLE_CHECKS_WARNINGS_AS_ERRORS covers each of them.
 * The plugin checks its settings as the build runs and owns no task, so escalation fails the build at completion.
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
            throw GradleException("Warnings escalated to errors because $SETTING is enabled: ${errors.joinToString("; ")}")
        }
    }

    companion object {
        private const val SETTING = "GRADLE_CHECKS_WARNINGS_AS_ERRORS"

        fun fromEnvironment(environment: Map<String, String>, log: (String) -> Unit) = ChecksWarnings(environment[SETTING].toBoolean(), log)
    }
}
