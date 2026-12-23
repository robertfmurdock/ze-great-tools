package com.zegreatrob.tools.digger

/**
 * Tells whether a plugin convention, rather than the caller, supplies a property without changing its value.
 * A caller's set() or unsetConvention() bypasses the marked convention, so only omission is detected.
 * Mirrors Fingerprint's helper of the same name, which marks a whole provider.
 */
internal class ConventionUse {
    @Volatile
    private var used = false

    /** Returns the plugin's [default], recording that the convention supplied it. */
    fun <T : Any> default(value: T): T = value.also { used = true }

    @Synchronized
    fun usedWhile(read: () -> Unit): Boolean {
        used = false
        read()
        return used
    }
}
