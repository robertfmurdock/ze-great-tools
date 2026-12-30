package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
object TagWarnings {
    const val OMITTED_PUSH_SCOPE = "Push scope is omitted, so Tagger pushes all local tags. " +
        "The next major release will push only the requested tag by default. " +
        "To keep today's behavior, set push scope to 'all'. To adopt the new default now, set it to 'requested' " +
        "(CLI --push-scope, Action push-scope, Gradle tagger { pushScope }, .tagger \"pushScope\")."

    fun forConfiguration(pushScope: String?): List<String> = listOfNotNull(OMITTED_PUSH_SCOPE.takeIf { pushScope == null })

    const val OMITTED_PROVENANCE = "The provenance default was used. It disables verification of the calculation record. " +
        "The next major release will require the record from calculation when tagging. " +
        "In Gradle, set the value before its first read. " +
        "To keep today's behavior, set provenance to 'disabled'. To adopt the new default now, set it to 'required' " +
        "for both calculation and tagging and transfer the record with the build."

    const val OMITTED_CONFLICT_CHECK = "The failOnTagConflict default was used. It allows another tag on HEAD to skip publication with a warning. " +
        "The next major release will fail if HEAD has another tag but lacks the requested tag. " +
        "In Gradle, set the value before its first read. " +
        "To keep today's behavior, set failOnTagConflict to false. To adopt the new default now, set it to true " +
        "(CLI --fail-on-tag-conflict, Action fail-on-tag-conflict)."

    fun forCalculation(provenance: String?): List<String> = listOfNotNull(OMITTED_PROVENANCE.takeIf { provenance == null })

    fun forConfiguration(pushScope: String?, provenance: String?, failOnTagConflict: Boolean?): List<String> = forConfiguration(pushScope) + forCalculation(provenance) + listOfNotNull(OMITTED_CONFLICT_CHECK.takeIf { failOnTagConflict == null })
}

/** The message format every Tagger adapter uses for its warning channel. */
@InternalToolsApi
object WarningMessages {
    fun line(message: String) = "WARNING: $message"

    fun escalation(warnings: List<String>) = "Warnings escalated to errors because warningsAsErrors is enabled: ${warnings.joinToString("; ")}"
}
