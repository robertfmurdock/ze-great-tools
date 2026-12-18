@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

internal class ListingFields(private val fields: List<WorkCardField>, private val filter: WorkCardFilter?) {
    init {
        require(fields.map { it.name }.distinct().size == fields.size) { "Duplicate work card field names." }
    }

    private val filterField = filter?.let { requested ->
        requireNotNull(fields.find { it.name == requested.field }) { "Unknown work card field '${requested.field}'." }
    }

    fun select(lines: List<String>): SelectedCard? {
        val value = filterField?.valueIn(lines)
        if (filter != null && !filter.matches(value)) return null
        return SelectedCard(lines, value)
    }

    inner class SelectedCard(private val lines: List<String>, private val filterValue: String?) {
        fun title(filename: String) = lines.drop(lines.frontmatterLength())
            .firstOrNull { it.startsWith("# ") }?.removePrefix("# ") ?: filename

        fun values() = fields.mapNotNull { field ->
            val value = if (field.name == filterField?.name) filterValue else field.valueIn(lines)
            value?.let { field.name to it }
        }.toMap()
    }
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
