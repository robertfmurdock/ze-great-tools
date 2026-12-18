package com.zegreatrob.tools.workcards

import kotlin.time.Instant

private val idOrder = compareBy(ListedWorkCard::number, ListedWorkCard::id, { it.status.ordinal })

internal fun WorkCardLayout.orderCards(
    cards: List<ListedWorkCard>,
    fields: List<WorkCardField>,
    completion: String?,
    direction: String?,
    sort: String?,
): List<ListedWorkCard> {
    if (completion == null && (sort == null || sort == "id")) {
        require(direction == null) { "Set --sort=created, entered or field:NAME before using --direction." }
        return cards.sortedWith(idOrder)
    }
    require(direction == null || direction in listOf("newest", "oldest")) { "Use --direction=newest or --direction=oldest." }
    val archived = if (completion == null) emptyList() else cards.filter { it.status == WorkCardStatus.ARCHIVED }
    val times = when {
        completion == "git" -> archiveTimes(archived)
        completion != null -> archived.fieldTimes(fields, completion, legacy = true)
        sort == "created" || sort == "entered" -> historyTimes(cards, sort)
        else -> cards.fieldTimes(fields, requireNotNull(sort), legacy = false)
    }
    val chronological = compareBy<ListedWorkCard> { times[it.path] }
    val order = if (direction == "oldest") chronological else chronological.reversed()
    return cards.sortedWith(compareBy<ListedWorkCard> { times[it.path] == null }.then(order).then(idOrder).thenBy(ListedWorkCard::path))
        .map {
            when {
                times[it.path] != null -> it
                completion != null -> it.copy(completionUnknown = true)
                else -> it.copy(unknownDate = sort)
            }
        }
}

private val dateSyntax = Regex("""[0-9]{4}-[0-9]{2}-[0-9]{2}(?:T(?:[01][0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]Z)?""")

private fun String.dateTime(): Long? {
    if (!dateSyntax.matches(this)) return null
    return runCatching { Instant.parse(if (length == 10) this + "T00:00:00Z" else this).epochSeconds }.getOrNull()
}

private fun List<ListedWorkCard>.fieldTimes(fields: List<WorkCardField>, selector: String, legacy: Boolean): Map<String, Long?> {
    val field = selector.removePrefix("field:")
    require(selector.startsWith("field:") && field.isNotBlank()) {
        if (legacy) "Use --completion=git or --completion=field:NAME." else "Use --sort=id, created, entered or field:NAME."
    }
    val purpose = if (legacy) "completion" else "sort"
    require(fields.any { it.name == field }) { "Unknown $purpose field '$field'. Configure that work card field first." }
    return associate { it.path to it.fields[field]?.dateTime() }
}
