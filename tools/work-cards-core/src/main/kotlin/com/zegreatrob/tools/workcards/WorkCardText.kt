package com.zegreatrob.tools.workcards

/** Plain-text walkthrough input: header, numbered card lines, local references, then any [guidance]. */
fun WorkCard.toText(guidance: String? = null): String = listOfNotNull(
    numberedCard(),
    referenceSection(),
    guidance?.takeIf { it.isNotBlank() },
).joinToString("\n\n")

private fun WorkCard.numberedCard() = (listOf("$id (${status.label}) — $path") + numberedLines())
    .joinToString("\n")

private fun WorkCard.numberedLines() = lines.mapIndexed { index, line ->
    if (line.isEmpty()) "${index + 1} |" else "${index + 1} | $line"
}

private fun WorkCard.referenceSection() = references.takeIf { it.isNotEmpty() }
    ?.joinToString("\n", prefix = "Local references (card line → target)\n") { "${it.line} → ${it.target}" }
