package com.zegreatrob.tools.workcards

/** A value [listWorkCards] reads from each card [source], or [missing] when the card has none. */
data class WorkCardField(val name: String, val source: WorkCardFieldSource, val missing: String)

sealed interface WorkCardFieldSource {
    /**
     * The first capture group (or whole match) of the last line matching [pattern] under the card's
     * `## [section]` heading, up to the next `## ` heading.
     */
    data class SectionPattern(val section: String, val pattern: Regex) : WorkCardFieldSource

    /** The value of the top-level `[key]: value` line in the card's leading `---` frontmatter block. */
    data class FrontmatterKey(val key: String) : WorkCardFieldSource
}
