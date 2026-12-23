package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
object TagWarnings {
    const val OMITTED_PUSH_SCOPE = "DEPRECATION: Push scope is omitted, so Tagger pushes all local tags. " +
        "The January 2027 major release will push only the requested tag by default. " +
        "Set push scope to 'all' to keep pushing all local tags, or 'requested' to adopt the new default " +
        "(CLI --push-scope, Action push-scope, Gradle tagger { pushScope }, .tagger \"pushScope\")."

    fun forConfiguration(pushScope: String?): List<String> = listOfNotNull(OMITTED_PUSH_SCOPE.takeIf { pushScope == null })
}
