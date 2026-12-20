package com.zegreatrob.tools.tagger.core

import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path

internal actual fun readRecord(path: String): String? = try {
    Files.readString(Path.of(path))
} catch (_: NoSuchFileException) {
    null
}

internal actual fun createRecord(path: String, content: String) {
    try {
        Files.writeString(Path.of(path), content, java.nio.file.StandardOpenOption.CREATE_NEW)
    } catch (_: java.nio.file.FileAlreadyExistsException) {
        // The caller checks the existing pair.
    }
}
