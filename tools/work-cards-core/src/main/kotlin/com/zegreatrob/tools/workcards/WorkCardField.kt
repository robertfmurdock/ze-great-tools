package com.zegreatrob.tools.workcards

/**
 * A value [listWorkCards] reads from each card: the first capture group (or whole match) of the last line
 * matching [pattern] under the card's `## [section]` heading, or [missing] when no line matches.
 */
data class WorkCardField(val name: String, val section: String, val pattern: Regex, val missing: String)
