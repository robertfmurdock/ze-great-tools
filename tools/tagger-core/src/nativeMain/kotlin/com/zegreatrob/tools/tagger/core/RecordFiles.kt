package com.zegreatrob.tools.tagger.core

import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.EEXIST
import platform.posix.ENOENT
import platform.posix.EOF
import platform.posix.errno
import platform.posix.fclose
import platform.posix.ferror
import platform.posix.fgetc
import platform.posix.fopen
import platform.posix.fputs

@OptIn(ExperimentalForeignApi::class)
internal actual fun readRecord(path: String): String? {
    val file = fopen(path, "r") ?: if (errno == ENOENT) return null else error("Cannot read $path")
    return try {
        buildString {
            var next = fgetc(file)
            while (next != EOF) {
                append(next.toChar())
                next = fgetc(file)
            }
            check(ferror(file) == 0) { "Cannot read $path" }
        }
    } finally {
        fclose(file)
    }
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun createRecord(path: String, content: String) {
    val file = fopen(path, "wx") ?: if (errno == EEXIST) return else error("Cannot create $path")
    val written = fputs(content, file)
    check(fclose(file) == 0 && written >= 0) { "Cannot write $path" }
}
