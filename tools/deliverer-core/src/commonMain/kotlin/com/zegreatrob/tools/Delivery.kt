package com.zegreatrob.tools

enum class DeliveryState { SUCCESS, DEFERRED, PENDING, FAILED, CLEARED }

class DeliveryEvidence(private val origin: DeliveryState?, private val items: Map<String, DeliveryState>) {
    fun hasItem(name: String) = name in items

    operator fun get(name: String) = items[name] ?: origin
}

enum class CentralAction { DEFER, SKIP, RECONCILE, SUBMIT }

fun centralAction(name: String, origin: String, state: DeliveryState?, paused: Boolean, stagingClear: Boolean, fresh: String?): CentralAction = when {
    paused && state == null -> CentralAction.DEFER
    paused || (state == DeliveryState.SUCCESS && !stagingClear) -> CentralAction.SKIP
    stagingClear || state == DeliveryState.DEFERRED -> CentralAction.RECONCILE
    fresh == origin && state == null -> CentralAction.SUBMIT
    state == null -> error("Missing Central history for $name:$origin. Inspect staging before retry.")
    else -> error("Check ${state.name.lowercase()} Central delivery of $name:$origin before confirming --staging-clear")
}

fun duePlugins(selected: Set<String>, history: DeliveryEvidence, fresh: Boolean) = selected.filterTo(linkedSetOf()) { id ->
    when (val state = history[id]) {
        DeliveryState.SUCCESS -> false

        DeliveryState.DEFERRED -> true

        DeliveryState.CLEARED -> {
            require(history.hasItem(id)) { "Clear only the individual plugin $id before retry." }
            true
        }

        null -> {
            require(fresh) { "Missing Portal history for $id. Inspect the plugin before retry." }
            true
        }

        else -> error("Inspect ${state.name.lowercase()} Portal delivery of $id before retry.")
    }
}
