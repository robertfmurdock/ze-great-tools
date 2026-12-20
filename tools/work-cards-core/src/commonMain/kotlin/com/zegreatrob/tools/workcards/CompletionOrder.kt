package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.adapter.git.RepositoryDepth
import com.zegreatrob.tools.adapter.git.repositoryDepth
import kotlin.time.Instant

private val idOrder = compareBy(ListedWorkCard::number, ListedWorkCard::id, { it.status.ordinal })

internal sealed interface CardOrder {
    data object Id : CardOrder
    class ByDate(val source: CardDate, val oldestFirst: Boolean) : CardOrder
}

internal sealed interface CardDate {
    val label: String

    data object ArchivePath : CardDate {
        override val label = "completion"
    }

    class Field(val name: String, val archivedOnly: Boolean) : CardDate {
        override val label = if (archivedOnly) "completion" else "field:$name"
    }
}

internal fun cardOrder(sort: String?, completion: String?, direction: String?, fields: List<WorkCardField>): CardOrder {
    require(sort == null || completion == null) { "Choose either --sort or deprecated --completion, then remove the other." }
    val selector = completion ?: sort ?: "id"
    if (completion == null && selector == "id") {
        require(direction == null) { "Set --sort=created, entered or field:NAME before using --direction." }
        return CardOrder.Id
    }
    val oldestFirst = when (direction) {
        null, "newest" -> false
        "oldest" -> true
        else -> throw IllegalArgumentException("Use --direction=newest or --direction=oldest.")
    }
    val source = when {
        completion == "git" -> CardDate.ArchivePath
        completion != null -> fields.dateField(completion, archivedOnly = true)
        else -> HistoryEvent.entries.find { it.label == selector } ?: fields.dateField(selector, archivedOnly = false)
    }
    return CardOrder.ByDate(source, oldestFirst)
}

internal fun WorkCardLayout.orderCards(
    cards: List<ListedWorkCard>,
    order: CardOrder,
    warn: (String) -> Unit,
): List<ListedWorkCard> = when (order) {
    CardOrder.Id -> cards.sortedWith(idOrder)
    is CardOrder.ByDate -> cards.byDate(order, dates(cards, order.source, warn))
}

private fun WorkCardLayout.dates(
    cards: List<ListedWorkCard>,
    source: CardDate,
    warn: (String) -> Unit,
): Map<String, Long?> = when (source) {
    is HistoryEvent -> gitDates(cards, source.description(cards), warn) { historyTimes(it, source) }

    CardDate.ArchivePath -> gitDates(cards.archived(), "Archive completion", warn) { archiveTimes(it) }

    is CardDate.Field -> (if (source.archivedOnly) cards.archived() else cards)
        .associate { it.path to it.fields[source.name]?.dateTime() }
}

private fun HistoryEvent.description(cards: List<ListedWorkCard>) = when {
    this == HistoryEvent.CREATED -> "Card creation"
    cards.all { it.status == WorkCardStatus.ARCHIVED } -> "Archive entry"
    cards.all { it.status == WorkCardStatus.ACTIVE } -> "Active status entry"
    else -> "Status entry"
}

private fun WorkCardLayout.gitDates(
    cards: List<ListedWorkCard>,
    event: String,
    warn: (String) -> Unit,
    read: (List<ListedWorkCard>) -> Map<String, Long?>,
): Map<String, Long?> {
    if (cards.isEmpty()) return emptyMap()
    return when (repositoryDepth(workspace.absoluteNormalized().absolutePathString)) {
        RepositoryDepth.FULL -> read(cards)

        RepositoryDepth.INDETERMINATE -> emptyMap()

        RepositoryDepth.SHALLOW -> {
            warn("This checkout is shallow. $event dates are unknown. Fetch full history and rerun, or sort by a recorded date field if your project has one.")
            emptyMap()
        }
    }
}

private fun List<ListedWorkCard>.archived() = filter { it.status == WorkCardStatus.ARCHIVED }

private fun List<ListedWorkCard>.byDate(order: CardOrder.ByDate, times: Map<String, Long?>): List<ListedWorkCard> {
    val chronological = compareBy<ListedWorkCard> { times[it.path] }
    val byTime = if (order.oldestFirst) chronological else chronological.reversed()
    return sortedWith(compareBy<ListedWorkCard> { times[it.path] == null }.then(byTime).then(idOrder).thenBy(ListedWorkCard::path))
        .map { if (times[it.path] == null) it.copy(unknownDate = order.source.label) else it }
}

private val dateSyntax = Regex("""[0-9]{4}-[0-9]{2}-[0-9]{2}(?:T(?:[01][0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]Z)?""")

private fun String.dateTime(): Long? {
    if (!dateSyntax.matches(this)) return null
    return runCatching { Instant.parse(if (length == 10) this + "T00:00:00Z" else this).epochSeconds }.getOrNull()
}

private fun List<WorkCardField>.dateField(selector: String, archivedOnly: Boolean): CardDate.Field {
    val field = selector.removePrefix("field:")
    require(selector.startsWith("field:") && field.isNotBlank()) {
        if (archivedOnly) "Use --completion=git or --completion=field:NAME." else "Use --sort=id, created, entered or field:NAME."
    }
    val purpose = if (archivedOnly) "completion" else "sort"
    require(any { it.name == field }) { "Unknown $purpose field '$field'. Configure that work card field first." }
    return CardDate.Field(field, archivedOnly)
}
