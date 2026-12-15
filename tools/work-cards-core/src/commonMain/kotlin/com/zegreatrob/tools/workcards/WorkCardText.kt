package com.zegreatrob.tools.workcards

/** Reports the whole card or one named section. Invalid selections throw [IllegalArgumentException]. */
fun WorkCardLayout.explainWorkCard(cardId: String, section: String? = null): String = explainWorkCard(cardId, section, null)

fun WorkCardLayout.explainWorkCard(
    cardId: String,
    section: String?,
    renderMarkdown: ((String) -> String)?,
): String = when (val lookup = findWorkCard(cardId)) {
    is WorkCardLookup.Failure -> throw IllegalArgumentException(lookup.message)

    is WorkCardLookup.Found -> lookup.card.run {
        report(section?.let { sectionLines(it.trim()) } ?: (1..lines.size), renderMarkdown)
    }
}

fun WorkCard.toText(): String = report(1..lines.size)

private fun WorkCard.report(range: IntRange, renderMarkdown: ((String) -> String)? = null): String {
    val header = "$id (${status.label}) — $path"
    val body = renderMarkdown?.invoke(range.joinToString("\n") { lines[it - 1] }) ?: range.joinToString("\n") { number ->
        val line = lines[number - 1]
        if (line.isEmpty()) "$number |" else "$number | $line"
    }
    val links = references.filter { it.line in range }.takeIf { it.isNotEmpty() }
        ?.joinToString("\n", prefix = "Local references (card line → target)\n") { "${it.line} → ${it.target}" }
    val report = if (range.isEmpty()) header else "$header\n$body"
    return listOfNotNull(report, links).joinToString("\n\n")
}

private data class Heading(val line: Int, val level: Int, val title: String)

private val heading = Regex(""" {0,3}(#{1,6})([ \t].*)?""")
private val closingHashes = Regex("""[ \t]+#+$""")
private val fence = Regex("""^ {0,3}(`{3,}|~{3,})""")

private fun WorkCard.headings(): List<Heading> {
    var closingFence: Regex? = null
    return lines.mapIndexedNotNull { index, line ->
        if (closingFence != null) {
            if (closingFence.matches(line)) closingFence = null
            return@mapIndexedNotNull null
        }
        fence.find(line)?.groupValues?.get(1)?.let { marker ->
            closingFence = Regex(""" {0,3}${marker.first()}{${marker.length},}[ \t]*""")
        }
        heading.matchEntire(line)?.destructured?.let { (marks, title) ->
            Heading(index + 1, marks.length, title.trimEnd().replace(closingHashes, "").trim())
        }
    }
}

private fun WorkCard.sectionLines(name: String): IntRange {
    require(name.isNotEmpty()) { "Supply a nonblank section name." }
    val headings = headings()
    val start = uniqueHeading(headings, name)
    val next = headings.firstOrNull { it.line > start.line && it.level <= start.level }
    return start.line..(next?.line?.minus(1) ?: lines.size)
}

private fun WorkCard.uniqueHeading(headings: List<Heading>, name: String): Heading {
    val matches = headings.filter { it.title.equals(name, ignoreCase = true) }
    require(matches.isNotEmpty()) { "No section '$name' in $path." }
    require(matches.size == 1) {
        "Multiple sections named '$name' in $path at lines ${matches.joinToString { it.line.toString() }}."
    }
    return matches.single()
}
