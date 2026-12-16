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
    val completionUnknown: Boolean = false,
)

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
): List<ListedWorkCard> = listWorkCards(selection, fields, filter, null)

fun WorkCardLayout.listWorkCards(
    selection: WorkCardListStatus,
    fields: List<WorkCardField> = emptyList(),
    filter: WorkCardFilter? = null,
    completion: String?,
    direction: String? = null,
): List<ListedWorkCard> {
    require(fields.map { it.name }.distinct().size == fields.size) { "Duplicate work card field names." }
    val matches = filter?.let { requested ->
        val field = requireNotNull(fields.find { it.name == requested.field }) { "Unknown work card field '${requested.field}'." }
        fun(lines: List<String>) = requested.matches(field.valueIn(lines))
    }
    val cards = selectedLocations(selection)
        .flatMap { (status, directoryName) -> cardsAt(status, directoryName, fields, matches) }
    val ordered = orderCards(cards, fields, completion, direction)
    if (fields.isEmpty()) return ordered
    return ordered.map { card ->
        card.copy(fields = fields.associate { it.name to (card.fields[it.name] ?: it.missing) })
    }
}

private fun WorkCardLayout.selectedLocations(selection: WorkCardListStatus) = listOfNotNull(
    (selection != WorkCardListStatus.ARCHIVED).takeIf { it }?.let { WorkCardStatus.ACTIVE to activeDirectory },
    (selection != WorkCardListStatus.ACTIVE).takeIf { it }?.let { WorkCardStatus.ARCHIVED to archivedDirectory },
)

private fun WorkCardLayout.cardsAt(
    status: WorkCardStatus,
    directoryName: String,
    fields: List<WorkCardField>,
    matches: ((List<String>) -> Boolean)?,
): List<ListedWorkCard> {
    val directory = workspace.resolve(directoryName)
    require(directory.isDirectory) { "Work card directory does not exist: $directoryName" }
    return directory.listFiles().orEmpty()
        .filter { it.isFile && workCardFileId.matches(it.name) }
        .mapNotNull { file ->
            val lines = file.readLines()
            if (matches?.invoke(lines) == false) return@mapNotNull null
            file.toListedWorkCard(status, file.relativePathFrom(workspace), fields, lines)
        }
}

private val workCardFileId = Regex("([A-Za-z]+-([0-9]+))-.*\\.md")

private fun WorkspaceFile.toListedWorkCard(
    status: WorkCardStatus,
    path: String,
    fields: List<WorkCardField>,
    lines: List<String>,
): ListedWorkCard {
    val match = workCardFileId.matchEntire(name) ?: error("Filtered work card filename no longer matches: $name")
    val digits = match.groupValues[2]
    return ListedWorkCard(
        id = match.groupValues[1],
        number = digits.toIntOrNull() ?: throw NumberFormatException("For input string: \"$digits\""),
        title = lines.drop(lines.frontmatterLength()).firstOrNull { it.startsWith("# ") }?.removePrefix("# ") ?: name,
        status = status,
        path = path,
        fields = fields.mapNotNull { field -> field.valueIn(lines)?.let { field.name to it } }.toMap(),
    )
}

private fun WorkCardField.valueIn(lines: List<String>) = when (source) {
    is WorkCardFieldSource.SectionPattern -> source.valueIn(lines)
    is WorkCardFieldSource.FrontmatterKey -> source.valueIn(lines)
}

private fun WorkCardFieldSource.SectionPattern.valueIn(lines: List<String>) = lines
    .dropWhile { it.trim() != "## $section" }
    .drop(1)
    .takeWhile { !it.startsWith("## ") }
    .mapNotNull { pattern.find(it) }
    .lastOrNull()
    ?.let { it.groupValues.getOrNull(1) ?: it.value }

private fun WorkCardFieldSource.FrontmatterKey.valueIn(lines: List<String>) = lines
    .take(lines.frontmatterLength())
    .firstNotNullOfOrNull { line -> line.removePrefix("$key:").takeIf { it != line } }
    ?.trim()
    ?.unquoted()
    ?.takeIf { it.isNotEmpty() }

/** Line count of a leading `---` block, including both delimiters; 0 when the card has none. */
private fun List<String>.frontmatterLength(): Int {
    if (firstOrNull()?.trim() != "---") return 0
    val closing = drop(1).indexOfFirst { it.trim() == "---" }
    return if (closing < 0) 0 else closing + 2
}

private fun String.unquoted() = if (length >= 2 && first() == last() && first() in "\"'") substring(1, length - 1) else this

fun List<ListedWorkCard>.toText(selection: WorkCardListStatus): String = toText(selection, linkPaths = true)

fun List<ListedWorkCard>.toText(selection: WorkCardListStatus, linkPaths: Boolean): String {
    val summary = "**${selection.label.replaceFirstChar(Char::uppercase)} work cards ($size)**"
    if (isEmpty()) return "$summary\n\nNo work cards found."
    return (
        listOf(summary, "") + map { card ->
            val status = if (selection == WorkCardListStatus.ALL) " (${card.status.label})" else ""
            val linkText = "`${card.path}`"
            val fields = card.fields.values.joinToString("") { " · ${it.escapeMarkdownInline()}" }
            val unknown = if (card.completionUnknown) " · completion unknown" else ""
            val path = if (linkPaths) "[$linkText](${card.path.markdownTarget()})" else linkText
            "- ${card.title.escapeMarkdownTitle()}$status$fields$unknown · $path"
        }
        ).joinToString("\n")
}

private fun String.escapeMarkdownInline() = replace(Regex("[\\\\`*_\\[\\]<>&~]")) { "\\${it.value}" }

private fun String.escapeMarkdownTitle(): String {
    val escaped = escapeMarkdownInline()
    if (firstOrNull() in listOf('#', '-', '+')) return "\\${escaped.first()}${escaped.drop(1)}"
    return escaped.replace(Regex("^([0-9]+)([.)])")) { "${it.groupValues[1]}\\${it.groupValues[2]}" }
}

private fun String.markdownTarget() = if (any { it.isWhitespace() || it == '(' || it == ')' }) "<$this>" else this
