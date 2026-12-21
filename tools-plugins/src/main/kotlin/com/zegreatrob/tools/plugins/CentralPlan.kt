package com.zegreatrob.tools.plugins

import java.time.LocalDate

internal typealias StatusWriter = (MavenArchive, String, String) -> Unit

internal fun writeStatus(archive: MavenArchive, context: String, state: String) {
    val fields = if (state == "deferred") arrayOf("-f", "state=pending", "-f", "description=$DEFERRAL") else arrayOf("-f", "state=$state")
    gh("api", "repos/$REPO/statuses/${archive.sha}", "--silent", "-f", "context=distribution/${archive.version}/$context", *fields)
}

internal class CentralPlan(
    val files: Map<String, ByteArray>,
    private val contexts: List<Pair<MavenArchive, String>>,
    private val paused: Boolean,
) {
    fun start(write: StatusWriter) {
        if (paused || files.isNotEmpty()) contexts.forEach { (archive, context) -> write(archive, context, if (paused) "deferred" else "pending") }
    }

    fun finish(write: StatusWriter) {
        if (!paused) contexts.forEach { (archive, context) -> write(archive, context, "success") }
    }
}

internal fun centralPlan(
    required: List<RequiredPublication>,
    date: LocalDate,
    fresh: String?,
    stagingClear: Boolean,
    history: (String) -> DeliveryHistory,
    remote: (String) -> String?,
): CentralPlan {
    val paused = date.isBefore(MavenReleasesPaused.resumeOn)
    val candidates = if (paused) required.filter { it.origin == fresh } else required
    val histories = candidates.map { it.origin }.distinct().associateWith(history)
    val deliveries = candidates.mapNotNull { item ->
        val state = histories.getValue(item.origin).state(Channel.Central, item.name)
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
        val whole = archive.versions.filterValues { it == archive.version }.keys == items.map { it.name }.toSet()
        if (whole && items.none { histories.getValue(it.origin).hasItem(Channel.Central, it.name) }) {
            listOf(archive to "Central")
        } else {
            items.map { archive to "Central/${it.name}" }
        }
    }
    return CentralPlan(files, contexts, paused)
}
