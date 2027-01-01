package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi

/** The message format every Tagger adapter uses for its warning channel. */
@InternalToolsApi
object WarningMessages {
    fun line(message: String) = "WARNING: $message"

    fun escalation(warnings: List<String>) = "Warnings escalated to errors because warningsAsErrors is enabled: ${warnings.joinToString("; ")}"
}
