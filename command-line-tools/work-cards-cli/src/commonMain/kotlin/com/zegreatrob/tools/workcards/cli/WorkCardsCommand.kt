package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.findOrSetObject
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.boolean

/** Every Work Cards command reports its warnings through one channel that warningsAsErrors can escalate. */
abstract class WorkCardsCommand(name: String) : CliktCommand(name = name) {
    private val warningsAsErrors by option(help = "Fail when the command warns (default: false). Only check keeps its report on failure.")
        .boolean()
        .default(false)
    private val warnings by findOrSetObject { Warnings() }

    protected fun warn(message: String) = warnings.add(message)

    /** Call before printing a result unless the command must preserve its findings on failure. */
    protected fun reportWarnings() {
        warnings.messages.forEach { echo("WARNING: $it", err = true) }
        if (warningsAsErrors && warnings.messages.isNotEmpty()) {
            throw CliktError(escalation(warnings.messages), statusCode = 1)
        }
    }
}

/** Kept on the Clikt context so in-process tests can seed a warning without depending on a production one. */
internal class Warnings {
    private val collected = mutableListOf<String>()
    val messages: List<String> get() = collected

    fun add(message: String) {
        collected += message
    }
}

private fun escalation(messages: List<String>) = "Warnings escalated to errors because warningsAsErrors is enabled: ${messages.joinToString("; ")}"
