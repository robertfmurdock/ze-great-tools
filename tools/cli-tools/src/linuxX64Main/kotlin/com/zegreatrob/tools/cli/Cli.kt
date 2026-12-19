package com.zegreatrob.tools.cli

import com.github.ajalt.clikt.core.CliktError
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath

private val files = FileSystem.SYSTEM

actual fun platformArgCorrection(args: Array<String>) = args

actual fun readFromFile(fileName: String): String? {
    val path = fileName.toPath()
    if (!files.exists(path)) return null
    return try {
        files.read(path) { readByteArray().decodeToString(throwOnInvalidSequence = true) }
    } catch (_: Exception) {
        throw CliktError("Cannot read $fileName as UTF-8")
    }
}

actual fun String.writeToFile(outputFile: String) {
    try {
        files.write(outputFile.toPath()) { writeUtf8(this@writeToFile) }
    } catch (_: IOException) {
        throw CliktError("Cannot write $outputFile")
    }
}

actual fun loadHelpResource(path: String): String {
    val directory = files.canonicalize("/proc/self/exe".toPath()).parent
    return readFromFile("$directory/$path") ?: error("Failed to load help resource: $path")
}
