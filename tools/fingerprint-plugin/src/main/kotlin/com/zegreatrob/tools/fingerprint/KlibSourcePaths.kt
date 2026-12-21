package com.zegreatrob.tools.fingerprint

import java.io.File
import java.nio.ByteBuffer
import java.util.zip.ZipFile

internal const val KLIB_STRINGS = "default/ir/strings.knt"
private const val MAX_ARCHIVE_BYTES = 64L * 1024 * 1024
private const val MAX_TABLE_BYTES = 1024 * 1024

internal fun File.containsKotlinSourceUnder(root: String): Boolean {
    return try {
        if (length() > MAX_ARCHIVE_BYTES) return false
        ZipFile(this).use { zip ->
            val entry = zip.getEntry(KLIB_STRINGS) ?: return false
            if (entry.size !in 1L..MAX_TABLE_BYTES.toLong()) return false
            val bytes = zip.getInputStream(entry).use { it.readNBytes(entry.size.toInt()) }
            ByteBuffer.wrap(bytes).containsSourcePath("$root/")
        }
    } catch (_: Exception) {
        // Unreadable archives and unknown encodings must not prevent raw fingerprinting.
        false
    }
}

// The outer table stores big-endian file sizes. Each compact per-file table
// starts with a negative string count, then unsigned varint lengths and UTF-8 data.
private fun ByteBuffer.containsSourcePath(prefix: String): Boolean {
    val files = int
    if (files !in 1..remaining() / Int.SIZE_BYTES) return false
    val sizes = duplicate()
    position(position() + files * Int.SIZE_BYTES)
    repeat(files) {
        val size = sizes.int
        if (slice(position(), size).hasSourceString(prefix)) return true
        position(position() + size)
    }
    return false
}

private fun ByteBuffer.hasSourceString(prefix: String): Boolean {
    val count = -int
    if (count !in 1..remaining()) return false
    val lengths = IntArray(count) { stringLength() }
    return lengths.any { length ->
        val start = position()
        position(start + length)
        if (length <= prefix.length) return@any false
        val value = String(array(), arrayOffset() + start, length, Charsets.UTF_8)
        value.startsWith(prefix) && (value.endsWith(".kt") || value.endsWith(".kts"))
    }
}

private fun ByteBuffer.stringLength(): Int {
    var length = 0
    for (shift in 0..14 step 7) {
        val byte = get().toInt()
        length = length or ((byte and 127) shl shift)
        if (byte >= 0) return length
    }
    error("String exceeds table limit")
}
