package com.zegreatrob.tools.fingerprint

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

/**
 * A convention read still matters after finalization, an override or an explicit clear.
 * Keep that history on the individual property, including a convention supplying no file.
 */
internal class ConventionUse {
    @Volatile
    private var used = false

    fun markingRestrictedProjects(convention: Provider<Set<String>>): Provider<Set<String>> = convention.map { projects ->
        if (projects.isNotEmpty()) used = true
        projects
    }

    fun <T : Any> absent(providers: ProviderFactory): Provider<T> = providers.provider {
        used = true
        null
    }

    @Synchronized
    fun wasUsedAfterResolving(read: () -> Unit): Boolean {
        read()
        return used
    }
}
