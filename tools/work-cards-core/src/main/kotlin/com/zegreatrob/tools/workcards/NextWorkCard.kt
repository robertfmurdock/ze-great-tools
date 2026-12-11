package com.zegreatrob.tools.workcards

import java.io.File
import java.math.BigInteger

/** Suggests an ID without reserving it. Both configured directories must be readable. */
fun WorkCardLayout.suggestNextWorkCardId(prefix: String): String {
    require(Regex("[A-Za-z]+").matches(prefix)) { "Invalid work card prefix: $prefix" }
    val numbers = listOf(activeDirectory, archivedDirectory).flatMap { directory -> cardNumbers(directory, prefix) }
    val next = (numbers.maxOrNull() ?: BigInteger.ZERO) + BigInteger.ONE
    require(next <= BigInteger.valueOf(Int.MAX_VALUE.toLong())) { "Work card number exceeds supported range for $prefix" }
    return "$prefix-$next"
}

private fun WorkCardLayout.cardNumbers(directoryName: String, prefix: String): List<BigInteger> {
    val directory = workspace.resolve(directoryName)
    require(directory.isDirectory) { "Work card directory does not exist: $directoryName" }
    val files = requireNotNull(directory.listFiles()) { "Cannot read work card directory: $directoryName" }
    val pattern = Regex("([A-Za-z]+)-([0-9]+)-.*\\.md")
    return files.filter(File::isFile).mapNotNull { file ->
        pattern.matchEntire(file.name)?.takeIf { it.groupValues[1].equals(prefix, ignoreCase = true) }
            ?.groupValues?.get(2)?.toBigInteger()
    }
}
