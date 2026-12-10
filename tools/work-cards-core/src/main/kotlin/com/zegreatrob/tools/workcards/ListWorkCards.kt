package com.zegreatrob.tools.workcards

import java.io.File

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
)

fun WorkCardLayout.listWorkCards(selection: WorkCardListStatus): List<ListedWorkCard> = selectedLocations(selection)
    .flatMap { (status, directoryName) -> cardsAt(status, directoryName) }
    .sortedWith(compareBy(ListedWorkCard::number, ListedWorkCard::id, { it.status.ordinal }))

private fun WorkCardLayout.selectedLocations(selection: WorkCardListStatus) = listOfNotNull(
    (selection != WorkCardListStatus.ARCHIVED).takeIf { it }?.let { WorkCardStatus.ACTIVE to activeDirectory },
    (selection != WorkCardListStatus.ACTIVE).takeIf { it }?.let { WorkCardStatus.ARCHIVED to archivedDirectory },
)

private fun WorkCardLayout.cardsAt(status: WorkCardStatus, directoryName: String): List<ListedWorkCard> {
    val directory = workspace.resolve(directoryName)
    require(directory.isDirectory) { "Work card directory does not exist: $directoryName" }
    return directory.listFiles().orEmpty()
        .filter { it.isFile && workCardFileId.matches(it.name) }
        .map { it.toListedWorkCard(status, it.relativeTo(workspace).invariantSeparatorsPath) }
}

private val workCardFileId = Regex("([A-Za-z]+-([0-9]+))-.*\\.md")

private fun File.toListedWorkCard(status: WorkCardStatus, path: String): ListedWorkCard {
    val match = workCardFileId.matchEntire(name) ?: error("Filtered work card filename no longer matches: $name")
    return ListedWorkCard(
        id = match.groupValues[1],
        number = match.groupValues[2].toInt(),
        title = useLines { lines -> lines.firstOrNull { it.startsWith("# ") }?.removePrefix("# ") } ?: name,
        status = status,
        path = path,
    )
}

fun List<ListedWorkCard>.toText(selection: WorkCardListStatus): String = (
    listOf("${selection.label.replaceFirstChar(Char::uppercase)} work cards ($size)") + map { card ->
        "${card.title} (${card.status.label}) — ${card.path}"
    }
    ).joinToString("\n")
