package com.zegreatrob.tools.fingerprint

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

/**
 * Tells whether a plugin convention, rather than the caller, supplies a property without changing its value.
 * A caller's set() or unsetConvention() bypasses the marked convention, so only omission is detected.
 */
internal class ConventionUse {
    @Volatile
    private var used = false

    fun <T : Any> marking(convention: Provider<T>): Provider<T> = convention.map { value -> value.also { used = true } }

    fun <T : Any> absent(providers: ProviderFactory): Provider<T> = providers.provider {
        used = true
        null
    }

    @Synchronized
    fun usedWhile(read: () -> Unit): Boolean {
        used = false
        read()
        return used
    }
}
