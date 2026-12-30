package com.zegreatrob.tools.digger

/**
 * Remember every use on this extension. Finalization can freeze the value and a later
 * override can replace it, but neither undoes a build's earlier read of the default.
 */
internal class ConventionUse {
    @Volatile
    private var used = false

    /** Returns the plugin's [default], recording that the convention supplied it. */
    fun <T : Any> default(value: T): T = value.also { used = true }

    @Synchronized
    fun wasUsedAfterResolving(read: () -> Unit): Boolean {
        read()
        return used
    }
}
