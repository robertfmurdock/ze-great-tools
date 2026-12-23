package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
object TagWarnings {
    const val OMITTED_PUSH_SCOPE = "Push scope is omitted, so Tagger pushes all local tags. " +
        "The next major release will push only the requested tag by default. " +
        "To keep today's behavior, set push scope to 'all'. To adopt the new default now, set it to 'requested' " +
        "(CLI --push-scope, Action push-scope, Gradle tagger { pushScope }, .tagger \"pushScope\")."

    fun forConfiguration(pushScope: String?): List<String> = listOfNotNull(OMITTED_PUSH_SCOPE.takeIf { pushScope == null })
}

/** The message format every Tagger adapter uses for its warning channel. */
@InternalToolsApi
object WarningMessages {
    fun line(message: String) = "WARNING: $message"

    fun escalation(warnings: List<String>) = "Warnings escalated to errors because warningsAsErrors is enabled: ${warnings.joinToString("; ")}"
}
