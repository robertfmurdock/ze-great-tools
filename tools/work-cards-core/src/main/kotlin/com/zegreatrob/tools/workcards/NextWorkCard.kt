package com.zegreatrob.tools.workcards

/** Suggests an ID without reserving it. Both configured directories must be readable. */
fun WorkCardLayout.suggestNextWorkCardId(prefix: String): String {
    require(Regex("[A-Za-z]+").matches(prefix)) { "Invalid work card prefix: $prefix" }
    val numbers = listOf(activeDirectory, archivedDirectory).flatMap { directory -> cardNumbers(directory, prefix) }
    val maximum = numbers.maxOrNull() ?: 0
    require(maximum < Int.MAX_VALUE) { "Work card number exceeds supported range for $prefix" }
    return "$prefix-${maximum + 1}"
}

private fun WorkCardLayout.cardNumbers(directoryName: String, prefix: String): List<Int> {
    val directory = workspace.resolve(directoryName)
    require(directory.isDirectory) { "Work card directory does not exist: $directoryName" }
    val files = requireNotNull(directory.listFiles()) { "Cannot read work card directory: $directoryName" }
    val pattern = Regex("([A-Za-z]+)-([0-9]+)-.*\\.md")
    return files.filter(WorkspaceFile::isFile).mapNotNull { file ->
        pattern.matchEntire(file.name)?.takeIf { it.groupValues[1].equals(prefix, ignoreCase = true) }
            ?.let { it.groupValues[2].toIntOrNull() ?: Int.MAX_VALUE }
    }
}
