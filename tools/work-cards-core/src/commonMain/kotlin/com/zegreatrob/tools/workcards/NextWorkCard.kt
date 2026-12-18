@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

/** Suggests an ID without reserving it. Both configured directories must be readable. */
@InternalToolsApi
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
    return files.mapNotNull { file ->
        val name = file.cardFileName() ?: return@mapNotNull null
        if (!name.prefix.equals(prefix, ignoreCase = true)) return@mapNotNull null
        name.digits.toIntOrNull() ?: Int.MAX_VALUE
    }
}
