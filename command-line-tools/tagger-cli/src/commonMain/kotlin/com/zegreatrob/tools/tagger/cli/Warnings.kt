package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.zegreatrob.tools.tagger.core.WarningMessages

/** Fails with the escalation message when [warnings] are errors; otherwise does nothing. */
internal fun CliktCommand.failIfEscalated(warnings: List<String>, warningsAsErrors: Boolean, format: OutputFormat) {
    if (!warningsAsErrors || warnings.isEmpty()) return
    val message = WarningMessages.escalation(warnings)
    when (format) {
        OutputFormat.JSON -> {
            echo(errorResponse(message, "WARNINGS_AS_ERRORS"))
            throw CliktError("", printError = false, statusCode = 1)
        }

        OutputFormat.TEXT -> throw CliktError(message)
    }
}

internal fun CliktCommand.printWarnings(warnings: List<String>) = warnings.forEach { echo(WarningMessages.line(it), err = true) }
