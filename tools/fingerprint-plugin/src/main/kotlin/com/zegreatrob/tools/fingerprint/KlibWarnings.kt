package com.zegreatrob.tools.fingerprint

import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.logging.Logging
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

internal fun Project.klibWarnings() = gradle.sharedServices.registerIfAbsent("fingerprintKlibWarnings", KlibWarnings::class.java) {
    it.parameters.root.set(rootDir)
}

internal abstract class KlibWarnings : BuildService<KlibWarnings.Parameters> {
    interface Parameters : BuildServiceParameters {
        val root: DirectoryProperty
    }

    private val inspected = ConcurrentHashMap.newKeySet<File>()

    fun inspect(file: File, owner: () -> String) {
        if (file.extension != "klib" || !inspected.add(file)) return
        val prefix = parameters.root.get().asFile.invariantSeparatorsPath + "/"
        if (file.containsSourcePath(prefix)) {
            Logging.getLogger(KlibWarnings::class.java).warn(
                "KLIB checkout path in ${owner()} ${file.name} ($STRINGS). Moving the checkout may change the bytes. " +
                    "Investigate -Xklib-relative-path-base and check source-map resolution if adopted.",
            )
        }
    }
}

private const val STRINGS = "default/ir/strings.knt"
private const val MAX_TABLE_BYTES = 1024 * 1024

private fun File.containsSourcePath(prefix: String): Boolean {
    return try {
        if (length() > 64L * MAX_TABLE_BYTES) return false
        ZipFile(this).use { zip ->
            val entry = zip.getEntry(STRINGS) ?: return false
            if (entry.size !in 1L..MAX_TABLE_BYTES.toLong()) return false
            val bytes = zip.getInputStream(entry).use { it.readNBytes(entry.size.toInt()) }
            ByteBuffer.wrap(bytes).containsSourcePath(prefix)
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
        length > prefix.length && String(array(), arrayOffset() + start, length, Charsets.UTF_8).let {
            it.startsWith(prefix) && (it.endsWith(".kt") || it.endsWith(".kts"))
        }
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
