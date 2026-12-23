package com.zegreatrob.tools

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

class PublishedCentralPlan<A> internal constructor(
    val files: Map<String, ByteArray>,
    private val contexts: List<Pair<A, String>>,
    private val paused: Boolean,
) {
    fun start(write: (A, String, String) -> Unit) {
        if (paused || files.isNotEmpty()) contexts.forEach { (archive, context) -> write(archive, context, if (paused) "deferred" else "pending") }
    }

    fun finish(write: (A, String, String) -> Unit) {
        if (!paused) contexts.forEach { (archive, context) -> write(archive, context, "success") }
    }
}

/** Supported recovery API for verified, already published releases. No tagging, signing or registry writes. */
object PublishedDelivery {
    private val checksums = listOf(".md5", ".sha1", ".sha256", ".sha512")

    fun state(history: Map<String, String>, channel: String, name: String) = history["$channel/$name"] ?: history[channel]

    fun <A : PublishedOrigin> central(
        required: List<PublishedModule<A>>,
        paused: Boolean,
        fresh: String?,
        stagingClear: Boolean,
        history: (String) -> Map<String, String>,
        remote: (String) -> String?,
    ): PublishedCentralPlan<A> {
        val candidates = if (paused) required.filter { it.origin == fresh } else required
        val histories = candidates.map { it.origin }.distinct().associateWith(history)
        val deliveries = candidates.mapNotNull { item ->
            val state = state(histories.getValue(item.origin), "Central", item.name)
            val files = when {
                paused && state == null -> emptyMap()
                paused || (state == "success" && !stagingClear) -> return@mapNotNull null
                stagingClear || state == "deferred" -> missingFiles(item, remote)
                fresh == item.origin && state == null -> item.files.mapValues { it.value.bytes }
                else -> error("Check $state Central delivery of ${item.name}:${item.origin} before confirming --staging-clear")
            }
            item to files
        }.toMap()
        val files = buildMap { deliveries.values.forEach { putAll(it) } }
        val contexts = deliveries.keys.groupBy { it.archive }.flatMap { (archive, items) ->
            val whole = archive.deployed == items.map { it.name }.toSet()
            if (whole && items.none { "Central/${it.name}" in histories.getValue(it.origin) }) {
                listOf(archive to "Central")
            } else {
                items.map { archive to "Central/${it.name}" }
            }
        }
        return PublishedCentralPlan(files, contexts, paused)
    }

    fun portalDue(selected: Set<String>, history: Map<String, String>, fresh: Boolean) = selected.filterTo(linkedSetOf()) { id ->
        when (val state = state(history, "Portal", id)) {
            "success" -> false

            "deferred", "cleared" -> true

            null -> {
                require(fresh) { "Missing Portal history for $id. Inspect the plugin before retry." }
                true
            }

            else -> error("Inspect $state Portal delivery of $id before retry.")
        }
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
