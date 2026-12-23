package com.zegreatrob.tools

import java.util.concurrent.ConcurrentHashMap

interface PublishedFile {
    val bytes: ByteArray
    val digest: String
}

interface PublishedOrigin {
    val version: String
    val deployed: Set<String>
}

interface PublishedModule<out A : PublishedOrigin> {
    val archive: A
    val name: String
    val files: Map<String, PublishedFile>
    val origin get() = archive.version
}

enum class CentralAvailability { PRESENT, MISSING, CONFLICT, UNCERTAIN }

enum class DeliveryState { SUCCESS, DEFERRED, PENDING, FAILED, CLEARED }

class DeliveryEvidence(private val origin: DeliveryState?, private val items: Map<String, DeliveryState>) {
    internal fun hasItem(name: String) = name in items

    operator fun get(name: String) = items[name] ?: origin
}

class PublishedCentralPlan internal constructor(
    val files: Map<String, ByteArray>,
    private val confirm: () -> Unit,
) {
    fun released() = confirm()
}

class PublishedPortalPlan internal constructor(val due: Set<String>) {
    private val remaining = ConcurrentHashMap.newKeySet<String>().apply { addAll(due) }
    private val pending = ConcurrentHashMap<String, () -> Unit>()

    fun begin(id: String, write: (String, DeliveryState) -> Unit) {
        require(id in due) { "Plugin $id is not due" }
        check(remaining.remove(id)) { "Plugin $id already attempted" }
        write(id, DeliveryState.PENDING)
        pending[id] = { write(id, DeliveryState.SUCCESS) }
    }

    fun accepted(id: String) = checkNotNull(pending.remove(id)) { "No pending submission for $id" }.invoke()
}

/** Supported recovery API for verified, already published releases. No tagging, signing or registry writes. */
object PublishedDelivery {
    private val checksums = listOf(".md5", ".sha1", ".sha256", ".sha512")

    fun <A : PublishedOrigin> central(
        required: List<PublishedModule<A>>,
        paused: Boolean,
        fresh: String?,
        stagingClear: Boolean,
        history: (String) -> DeliveryEvidence,
        remote: (String) -> String?,
        write: (A, String?, DeliveryState) -> Unit,
    ): PublishedCentralPlan {
        val candidates = if (paused) required.filter { it.origin == fresh } else required
        val histories = candidates.map { it.origin }.distinct().associateWith(history)
        val deliveries = candidates.mapNotNull { item ->
            val state = histories.getValue(item.origin)[item.name]
            val files = when {
                paused && state == null -> emptyMap()
                paused || (state == DeliveryState.SUCCESS && !stagingClear) -> return@mapNotNull null
                stagingClear || state == DeliveryState.DEFERRED -> missingFiles(item, remote)
                fresh == item.origin && state == null -> item.files.mapValues { it.value.bytes }
                state == null -> error("Missing Central history for ${item.name}:${item.origin}. Inspect staging before retry.")
                else -> error("Check ${state.name.lowercase()} Central delivery of ${item.name}:${item.origin} before confirming --staging-clear")
            }
            item to files
        }.toMap()
        val files = buildMap { deliveries.values.forEach { putAll(it) } }
        val scopes = deliveries.keys.groupBy { it.archive }.mapValues { (archive, items) ->
            val whole = archive.deployed == items.map { it.name }.toSet()
            if (whole && items.none { histories.getValue(it.origin).hasItem(it.name) }) {
                listOf(null)
            } else {
                items.map { it.name }
            }
        }
        fun record(state: DeliveryState) = scopes.forEach { (archive, names) -> names.forEach { write(archive, it, state) } }
        if (paused) {
            record(DeliveryState.DEFERRED)
        } else if (files.isNotEmpty()) {
            record(DeliveryState.PENDING)
        }
        return PublishedCentralPlan(files) { if (!paused) record(DeliveryState.SUCCESS) }
    }

    fun portal(selected: Set<String>, history: DeliveryEvidence, fresh: Boolean): PublishedPortalPlan {
        val due = selected.filterTo(linkedSetOf()) { id ->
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
        return PublishedPortalPlan(due)
    }

    fun availability(files: Map<String, PublishedFile>, remote: (String) -> String?): CentralAvailability {
        val payload = files.filterKeys { path -> checksums.none(path::endsWith) }
        val results = payload.map { (path, file) ->
            try {
                when (remote(path)) {
                    null -> CentralAvailability.MISSING
                    file.digest -> CentralAvailability.PRESENT
                    else -> CentralAvailability.CONFLICT
                }
            } catch (_: java.io.IOException) {
                CentralAvailability.UNCERTAIN
            }
        }
        if (CentralAvailability.CONFLICT in results) return CentralAvailability.CONFLICT
        val state = results.distinct().singleOrNull() ?: CentralAvailability.UNCERTAIN
        if (state != CentralAvailability.MISSING) return state
        val directory = payload.keys.first().substringBeforeLast('/') + "/"
        return try {
            if (remote(directory) == null && (files.keys - payload.keys).all { remote(it) == null }) CentralAvailability.MISSING else CentralAvailability.UNCERTAIN
        } catch (_: java.io.IOException) {
            CentralAvailability.UNCERTAIN
        }
    }

    private fun missingFiles(item: PublishedModule<*>, remote: (String) -> String?) = when (val state = availability(item.files, remote)) {
        CentralAvailability.PRESENT -> emptyMap()
        CentralAvailability.MISSING -> item.files.mapValues { it.value.bytes }
        else -> error("$state ${item.name}:${item.origin}. Inspect Central and staging before retry.")
    }
}
