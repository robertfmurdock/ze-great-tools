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
)

data class WorkCardFilter(val field: String, val value: String)

fun workCardFilter(field: String?, value: String?): WorkCardFilter? {
    require((field == null) == (value == null)) { "Both filter field and filter value are required." }
    return if (field != null && value != null) WorkCardFilter(field, value) else null
}

fun WorkCardLayout.listWorkCards(
    selection: WorkCardListStatus,
    fields: List<WorkCardField> = emptyList(),
    filter: WorkCardFilter? = null,
): List<ListedWorkCard> {
    require(fields.map { it.name }.distinct().size == fields.size) { "Duplicate work card field names." }
    val filterField = filter?.let { requested ->
        requireNotNull(fields.find { it.name == requested.field }) { "Unknown work card field '${requested.field}'." }
    }
    return selectedLocations(selection)
        .flatMap { (status, directoryName) -> cardsAt(status, directoryName, fields, filterField, filter?.value) }
        .sortedWith(compareBy(ListedWorkCard::number, ListedWorkCard::id, { it.status.ordinal }))
}

private fun WorkCardLayout.selectedLocations(selection: WorkCardListStatus) = listOfNotNull(
    (selection != WorkCardListStatus.ARCHIVED).takeIf { it }?.let { WorkCardStatus.ACTIVE to activeDirectory },
    (selection != WorkCardListStatus.ACTIVE).takeIf { it }?.let { WorkCardStatus.ARCHIVED to archivedDirectory },
)

private fun WorkCardLayout.cardsAt(
    status: WorkCardStatus,
    directoryName: String,
    fields: List<WorkCardField>,
    filterField: WorkCardField?,
    filterValue: String?,
): List<ListedWorkCard> {
    val directory = workspace.resolve(directoryName)
    require(directory.isDirectory) { "Work card directory does not exist: $directoryName" }
    return directory.listFiles().orEmpty()
        .filter { it.isFile && workCardFileId.matches(it.name) }
        .mapNotNull { file ->
            val lines = file.readLines()
            if (filterField != null && filterField.valueIn(lines) != filterValue) {
                null
            } else {
                file.toListedWorkCard(status, file.relativePathFrom(workspace), fields, lines)
            }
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
        fields = fields.associate { it.name to (it.valueIn(lines) ?: it.missing) },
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
            val path = if (linkPaths) "[$linkText](${card.path.markdownTarget()})" else linkText
            "- ${card.title.escapeMarkdownTitle()}$status$fields · $path"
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
