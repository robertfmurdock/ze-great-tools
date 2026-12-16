package com.zegreatrob.tools.workcards

import kotlin.time.Instant

private val idOrder = compareBy(ListedWorkCard::number, ListedWorkCard::id, { it.status.ordinal })

internal fun WorkCardLayout.orderCards(
    cards: List<ListedWorkCard>,
    fields: List<WorkCardField>,
    completion: String?,
    direction: String?,
): List<ListedWorkCard> {
    if (completion == null) {
        require(direction == null) { "Set --completion=git or --completion=field:NAME before using --direction." }
        return cards.sortedWith(idOrder)
    }
    require(direction == null || direction in listOf("newest", "oldest")) { "Use --direction=newest or --direction=oldest." }
    val archived = cards.filter { it.status == WorkCardStatus.ARCHIVED }
    val times = if (completion == "git") archiveTimes(archived) else archived.fieldTimes(fields, completion)
    val chronological = compareBy<ListedWorkCard> { times[it.path] }
    val order = if (direction == "oldest") chronological else chronological.reversed()
    return cards.map { it.copy(completionUnknown = times[it.path] == null) }
        .sortedWith(compareBy(ListedWorkCard::completionUnknown).then(order).then(idOrder).thenBy(ListedWorkCard::path))
}

private val dateSyntax = Regex("""[0-9]{4}-[0-9]{2}-[0-9]{2}(?:T(?:[01][0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]Z)?""")

private fun String.completionTime(): Long? {
    if (!dateSyntax.matches(this)) return null
    return runCatching { Instant.parse(if (length == 10) this + "T00:00:00Z" else this).epochSeconds }.getOrNull()
}

private fun List<ListedWorkCard>.fieldTimes(fields: List<WorkCardField>, completion: String): Map<String, Long?> {
    val field = completion.removePrefix("field:")
    require(completion.startsWith("field:") && field.isNotBlank()) { "Use --completion=git or --completion=field:NAME." }
    require(fields.any { it.name == field }) { "Unknown completion field '$field'. Configure that work card field first." }
    return associate { it.path to it.fields[field]?.completionTime() }
}
