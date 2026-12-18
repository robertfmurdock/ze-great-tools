package com.zegreatrob.tools.workcards

enum class WorkCardListStatus(val label: String) {
    ACTIVE("active"),
    ARCHIVED("archived"),
    ALL("all"),
}

data class ListedWorkCard(
    val id: String,
    val number: Int,
    val title: String,
    val status: WorkCardStatus,
    val path: String,
    /** Configured [WorkCardField] values by field name, in configured order. */
    val fields: Map<String, String> = emptyMap(),
    val completionUnknown: Boolean,
    val unknownDate: String?,
) {
    constructor(
        id: String,
        number: Int,
        title: String,
        status: WorkCardStatus,
        path: String,
        fields: Map<String, String> = emptyMap(),
        completionUnknown: Boolean = false,
    ) : this(id, number, title, status, path, fields, completionUnknown, null)

    fun copy(
        id: String = this.id,
        number: Int = this.number,
        title: String = this.title,
        status: WorkCardStatus = this.status,
        path: String = this.path,
        fields: Map<String, String> = this.fields,
        completionUnknown: Boolean = this.completionUnknown,
    ) = ListedWorkCard(id, number, title, status, path, fields, completionUnknown, unknownDate)
}

data class WorkCardFilter(val field: String, val value: String, val operator: String?) {
    constructor(field: String, value: String) : this(field, value, null)

    // Keep the original copy and copy$default signatures for compiled callers.
    fun copy(field: String = this.field, value: String = this.value) = WorkCardFilter(field, value, operator)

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

fun workCardFilter(field: String?, value: String?): WorkCardFilter? = workCardFilter(field, value, null)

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
    "Completion only dates archived paths. Use sortedWorkCards with entered or field:NAME. May be removed in next major version.",
    ReplaceWith("sortedWorkCards(selection, if (completion == \"git\") \"entered\" else completion, fields, filter, direction)"),
)
fun WorkCardLayout.listWorkCards(
    selection: WorkCardListStatus,
    fields: List<WorkCardField> = emptyList(),
    filter: WorkCardFilter? = null,
    completion: String?,
    direction: String? = null,
): List<ListedWorkCard> = sortedWorkCards(selection, null, fields, filter, direction, completion)

fun WorkCardLayout.sortedWorkCards(
    selection: WorkCardListStatus,
    sort: String?,
    fields: List<WorkCardField> = emptyList(),
    filter: WorkCardFilter? = null,
    direction: String? = null,
    completion: String? = null,
): List<ListedWorkCard> {
    require(sort == null || completion == null) { "Choose either --sort or deprecated --completion, then remove the other." }
    val listing = ListingFields(fields, filter)
    val cards = selectedLocations(selection).flatMap { (status, directory) -> cardsAt(status, directory, listing) }
    return orderCards(cards, fields, completion, direction, sort).withDisplayValues(fields)
}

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

fun List<ListedWorkCard>.toText(selection: WorkCardListStatus): String = toText(selection, linkPaths = true)

fun List<ListedWorkCard>.toText(selection: WorkCardListStatus, linkPaths: Boolean): String {
    val summary = "**${selection.label.replaceFirstChar(Char::uppercase)} work cards ($size)**"
    if (isEmpty()) return "$summary\n\nNo work cards found."
    return joinToString("\n", prefix = "$summary\n\n") { it.markdown(selection, linkPaths) }
}

private fun ListedWorkCard.markdown(selection: WorkCardListStatus, linkPaths: Boolean): String {
    val statusText = if (selection == WorkCardListStatus.ALL) " (${status.label})" else ""
    val linkText = "`$path`"
    val fieldText = fields.values.joinToString("") { " · ${it.escapeMarkdownInline()}" }
    val unknown = if (completionUnknown) " · completion unknown" else unknownDate?.let { " · ${it.escapeMarkdownInline()} unknown" }.orEmpty()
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
