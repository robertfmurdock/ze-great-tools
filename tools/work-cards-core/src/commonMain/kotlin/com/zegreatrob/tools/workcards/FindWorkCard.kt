@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

private val workCardId = Regex("[A-Za-z]+-[0-9]+")

@InternalToolsApi
fun WorkCardLayout.findWorkCard(input: String): WorkCardLookup {
    val id = input.trim().takeIf(workCardId::matches) ?: return WorkCardLookup.Malformed(input.trim())
    val matches = locations().flatMap { (status, directory) -> matchingFiles(directory, id).map { status to it } }
    return when (matches.size) {
        0 -> WorkCardLookup.Missing(id, listOf(activeDirectory, archivedDirectory))
        1 -> matches.single().let { (status, file) -> WorkCardLookup.Found(readCard(status, file, id.length)) }
        else -> WorkCardLookup.Ambiguous(id, matches.map { (_, file) -> relativePath(file) })
    }
}

private fun WorkCardLayout.locations() = listOf(
    WorkCardStatus.ACTIVE to workspace.resolve(activeDirectory),
    WorkCardStatus.ARCHIVED to workspace.resolve(archivedDirectory),
)

private fun matchingFiles(directory: WorkspaceFile, id: String) = directory.listFiles()
    .orEmpty()
    .filter { it.isFile && it.name.startsWith("$id-", ignoreCase = true) && it.name.endsWith(".md") }
    .sorted()

private fun WorkCardLayout.readCard(status: WorkCardStatus, file: WorkspaceFile, idLength: Int): WorkCard {
    val lines = file.readLines()
    return WorkCard(file.name.take(idLength), status, relativePath(file), lines, localReferences(file, lines))
}

private fun WorkCardLayout.relativePath(file: WorkspaceFile) = file.relativePathFrom(workspace)

private fun WorkCardLayout.localReferences(card: WorkspaceFile, lines: List<String>) = lines.flatMapIndexed { index, line ->
    line.linkDestinations()
        .mapNotNull { localTarget(card, it) }
        .map { WorkCardReference(index + 1, it) }
        .toList()
}

private fun WorkCardLayout.localTarget(card: WorkspaceFile, destination: String): String? {
    val path = destination.substringBefore('#')
    if (path.isBlank() || ':' in path || path.startsWith('/')) return null
    val root = workspace.normalize()
    val target = card.parentFile.resolve(path).normalize()
    if (!target.startsWith(root)) return null
    return target.relativePathFrom(root) + destination.substring(path.length)
}
