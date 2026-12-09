package com.zegreatrob.tools.workcards

import java.io.File

fun WorkCardLayout.findWorkCard(input: String): WorkCardLookup {
    val id = canonicalId(input) ?: return WorkCardLookup.Malformed(input.trim(), idPrefix)
    val matches = locations().flatMap { (status, directory) -> matchingFiles(directory, id).map { status to it } }
    return when (matches.size) {
        0 -> WorkCardLookup.Missing(id, listOf(activeDirectory, archivedDirectory))
        1 -> matches.single().let { (status, file) -> WorkCardLookup.Found(readCard(id, status, file)) }
        else -> WorkCardLookup.Ambiguous(id, matches.map { (_, file) -> relativePath(file) })
    }
}

private fun WorkCardLayout.canonicalId(input: String): String? {
    val prefixes = (setOf(idPrefix) + idAliases).joinToString("|") { Regex.escape(it) }
    return Regex("(?:$prefixes)-([1-9][0-9]*)", RegexOption.IGNORE_CASE)
        .matchEntire(input.trim())
        ?.groupValues
        ?.get(1)
        ?.let { "$idPrefix-$it" }
}

private fun WorkCardLayout.locations() = listOf(
    WorkCardStatus.ACTIVE to workspace.resolve(activeDirectory),
    WorkCardStatus.ARCHIVED to workspace.resolve(archivedDirectory),
)

private fun matchingFiles(directory: File, id: String) = directory.listFiles()
    .orEmpty()
    .filter { it.isFile && it.name.startsWith("$id-") && it.name.endsWith(".md") }
    .sorted()

private fun WorkCardLayout.readCard(id: String, status: WorkCardStatus, file: File): WorkCard {
    val lines = file.readLines()
    return WorkCard(id, status, relativePath(file), lines, localReferences(file, lines))
}

private fun WorkCardLayout.relativePath(file: File) = file.relativeTo(workspace).invariantSeparatorsPath

private val markdownLink = Regex("""\]\(<?([^\s>)]+)>?\)""")

private fun WorkCardLayout.localReferences(card: File, lines: List<String>) = lines.flatMapIndexed { index, line ->
    markdownLink.findAll(line)
        .mapNotNull { localTarget(card, it.groupValues[1]) }
        .map { WorkCardReference(index + 1, it) }
        .toList()
}

private fun WorkCardLayout.localTarget(card: File, destination: String): String? {
    val path = destination.substringBefore('#')
    if (path.isBlank() || ':' in path || path.startsWith('/')) return null
    val root = workspace.normalize()
    val target = card.parentFile.resolve(path).normalize()
    if (!target.startsWith(root)) return null
    return target.relativeTo(root).invariantSeparatorsPath + destination.substring(path.length)
}
