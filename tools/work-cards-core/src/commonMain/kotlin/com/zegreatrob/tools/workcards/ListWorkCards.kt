package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

enum class WorkCardListStatus(val label: String) {
    ACTIVE("active"),
    ARCHIVED("archived"),
    ALL("all"),
}

@InternalToolsApi
data class ListedWorkCard(
    val id: String,
    val number: Int,
    val title: String,
    val status: WorkCardStatus,
    val path: String,
    /** Configured [WorkCardField] values by field name, in configured order. */
    val fields: Map<String, String> = emptyMap(),
    internal val unknownDate: String? = null,
)

@InternalToolsApi
class WorkCardFilter internal constructor(
    internal val field: String,
    private val value: String,
    private val operator: String?,
) {
    private val threshold = operator?.let {
        require(it in listOf("lt", "lte", "gt", "gte")) { "Unknown filter operator '$it'. Use lt, lte, gt or gte." }
        requireNotNull(decimal(value)) { "Expected a decimal filter value, got '$value'." }
    }

    internal fun matches(actual: String?): Boolean {
        if (actual == null) return false
        if (threshold == null) return actual == value
        val comparison = decimal(actual)?.compareTo(threshold) ?: return false
        return when (operator) {
            "lt" -> comparison < 0
            "lte" -> comparison <= 0
            "gt" -> comparison > 0
            else -> comparison >= 0
        }
    }
}

private val decimalPattern = Regex("[+-]?[0-9]+([.][0-9]+)?")

private fun decimal(text: String): Decimal? {
    if (!decimalPattern.matches(text)) return null
    val digits = text.trimStart('+', '-')
    val whole = digits.substringBefore('.').trimStart('0')
    val fraction = digits.substringAfter('.', "").trimEnd('0')
    return Decimal(text.startsWith('-') && (whole.isNotEmpty() || fraction.isNotEmpty()), whole, fraction)
}

private class Decimal(val negative: Boolean, val whole: String, val fraction: String) : Comparable<Decimal> {
    override fun compareTo(other: Decimal): Int {
        if (negative != other.negative) return if (negative) -1 else 1
        val magnitude = compareValuesBy(this, other, { it.whole.length }, { it.whole }, { it.fraction })
        return if (negative) -magnitude else magnitude
    }
}

fun workCardFilter(field: String?, value: String?, operator: String?): WorkCardFilter? {
    if (field == null && value == null && operator == null) return null
    require(field != null && value != null) { "Both filter field and filter value are required." }
    return WorkCardFilter(field, value, operator)
}

fun WorkCardLayout.listWorkCards(
    selection: WorkCardListStatus,
    fields: List<WorkCardField> = emptyList(),
    filter: WorkCardFilter? = null,
): List<ListedWorkCard> = sortedWorkCards(selection, null, fields, filter)

@Deprecated(
    "Completion only dates archived paths. Use sortedWorkCards with entered or field:NAME. The next major release will remove this overload.",
    ReplaceWith("sortedWorkCards(selection, if (completion == \"git\") \"entered\" else completion, fields, filter, direction)"),
)
fun WorkCardLayout.listWorkCards(
    selection: WorkCardListStatus,
    fields: List<WorkCardField> = emptyList(),
    filter: WorkCardFilter? = null,
    completion: String?,
    direction: String? = null,
    warn: (String) -> Unit = {},
): List<ListedWorkCard> = sortedWorkCards(selection, null, fields, filter, direction, completion, warn)

fun WorkCardLayout.sortedWorkCards(
    selection: WorkCardListStatus,
    sort: String?,
    fields: List<WorkCardField> = emptyList(),
    filter: WorkCardFilter? = null,
    direction: String? = null,
    completion: String? = null,
    warn: (String) -> Unit = {},
): List<ListedWorkCard> {
    val order = cardOrder(sort, completion, direction, fields)
    completion?.let { warn(completionDeprecation(it)) }
    val cards = readCards(selection, ListingFields(fields, filter))
    return orderCards(cards, order, warn).withDisplayValues(fields)
}

private fun completionDeprecation(completion: String): String {
    val replacement = if (completion == "git") {
        "--sort=entered, which also dates active cards and can date renamed cards differently"
    } else {
        "--sort=$completion, which also dates active cards"
    }
    return "--completion=$completion is deprecated. The next major release will remove it. To migrate now, use $replacement."
}

internal fun WorkCardLayout.readCards(selection: WorkCardListStatus, listing: ListingFields) = selectedLocations(selection).flatMap { (status, directory) -> cardsAt(status, directory, listing) }

private fun WorkCardLayout.selectedLocations(selection: WorkCardListStatus) = when (selection) {
    WorkCardListStatus.ACTIVE -> listOf(WorkCardStatus.ACTIVE to activeDirectory)
    WorkCardListStatus.ARCHIVED -> listOf(WorkCardStatus.ARCHIVED to archivedDirectory)
    WorkCardListStatus.ALL -> listOf(WorkCardStatus.ACTIVE to activeDirectory, WorkCardStatus.ARCHIVED to archivedDirectory)
}

private fun WorkCardLayout.cardsAt(status: WorkCardStatus, directoryName: String, listing: ListingFields): List<ListedWorkCard> {
    val directory = workspace.resolve(directoryName)
    require(directory.isDirectory) { "Work card directory does not exist: $directoryName" }
    return directory.listFiles().orEmpty().mapNotNull { file ->
        val name = file.cardFileName() ?: return@mapNotNull null
        val card = listing.select(file.readLines()) ?: return@mapNotNull null
        val path = file.relativePathFrom(workspace)
        ListedWorkCard(name.id, name.number(), card.title(file.name), status, path, card.values())
    }
}

private fun WorkCardFileName.number() = digits.toIntOrNull() ?: throw NumberFormatException("For input string: \"$digits\"")

private fun List<ListedWorkCard>.withDisplayValues(fields: List<WorkCardField>): List<ListedWorkCard> {
    if (fields.isEmpty()) return this
    return map { card ->
        card.copy(fields = fields.associate { it.name to (card.fields[it.name] ?: it.missing) })
    }
}

fun workCardLimit(value: String?): Int? = when (value) {
    null, "all" -> null
    else -> requireNotNull(value.toIntOrNull()?.takeIf { it > 0 }) { "Use a positive integer or all for --limit. Received '$value'." }
}

// Keep the original JVM default-argument entry point for previously compiled Gradle plugins.
fun List<ListedWorkCard>.toText(selection: WorkCardListStatus, linkPaths: Boolean = true): String = toText(selection, linkPaths, limit = null)

fun List<ListedWorkCard>.toText(selection: WorkCardListStatus, linkPaths: Boolean = true, limit: Int?): String {
    val summary = "**${selection.label.replaceFirstChar(Char::uppercase)} work cards ($size)**"
    if (isEmpty()) return "$summary\n\nNo work cards found."
    val count = minOf(size, limit ?: size)
    val notice = if (count < size) " — showing $count. Use --limit=all for all matches." else ""
    return subList(0, count).joinToString("\n", prefix = "$summary$notice\n\n") { it.markdown(selection, linkPaths) }
}

private fun ListedWorkCard.markdown(selection: WorkCardListStatus, linkPaths: Boolean): String {
    val statusText = if (selection == WorkCardListStatus.ALL) " (${status.label})" else ""
    val linkText = "`$path`"
    val fieldText = fields.values.joinToString("") { " · ${it.escapeMarkdownInline()}" }
    val unknown = unknownDate?.let { " · ${it.escapeMarkdownInline()} unknown" }.orEmpty()
    val target = if (linkPaths) "[$linkText](${path.markdownTarget()})" else linkText
    return "- ${title.escapeMarkdownTitle()}$statusText$fieldText$unknown · $target"
}

private fun String.escapeMarkdownInline() = replace(Regex("[\\\\`*_\\[\\]<>&~]")) { "\\${it.value}" }

private fun String.escapeMarkdownTitle(): String {
    val escaped = escapeMarkdownInline()
    if (firstOrNull() in listOf('#', '-', '+')) return "\\${escaped.first()}${escaped.drop(1)}"
    return escaped.replace(Regex("^([0-9]+)([.)])")) { "${it.groupValues[1]}\\${it.groupValues[2]}" }
}

private fun String.markdownTarget() = if (any { it.isWhitespace() || it == '(' || it == ')' }) "<$this>" else this
