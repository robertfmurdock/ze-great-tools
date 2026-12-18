package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

/** A value [listWorkCards] reads from each card [source], or [missing] when the card has none. */
@InternalToolsApi
data class WorkCardField(val name: String, val source: WorkCardFieldSource, val missing: String) {
    companion object {
        /** Builds a field from adapter settings, which must name either [frontmatterKey], or both [section] and [pattern]. */
        fun from(name: String, missing: String?, section: String?, pattern: String?, frontmatterKey: String?): WorkCardField {
            requireNotNull(missing) { "Set 'missing' for field '$name' to a fallback such as 'Unassigned'." }
            val source = when {
                frontmatterKey != null && section == null && pattern == null -> WorkCardFieldSource.FrontmatterKey(frontmatterKey)

                frontmatterKey == null && section != null && pattern != null -> WorkCardFieldSource.SectionPattern(section, fieldPattern(pattern))

                else -> throw IllegalArgumentException(
                    "Work card field '$name' needs either frontmatterKey, or both section and pattern.",
                )
            }
            return WorkCardField(name, source, missing)
        }
    }
}

@InternalToolsApi
sealed interface WorkCardFieldSource {
    /**
     * The first capture group (or whole match) of the last line matching [pattern] under the card's
     * `## [section]` heading, up to the next `## ` heading.
     */
    data class SectionPattern(val section: String, val pattern: Regex) : WorkCardFieldSource

    /** The value of the top-level `[key]: value` line in the card's leading `---` frontmatter block. */
    data class FrontmatterKey(val key: String) : WorkCardFieldSource
}

internal expect fun fieldPattern(pattern: String): Regex
