@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import platform.posix.ENOENT
import platform.posix.S_IFDIR
import platform.posix.S_IFLNK
import platform.posix.S_IFMT
import platform.posix.S_IFREG
import platform.posix.errno
import platform.posix.free
import platform.posix.lstat
import platform.posix.realpath
import platform.posix.stat

internal actual class WorkspaceFailure(pathname: String) : Exception(pathname)

actual data class WorkspaceFile actual constructor(internal val pathname: String) : Comparable<WorkspaceFile> {
    actual override fun compareTo(other: WorkspaceFile) = pathname.compareTo(other.pathname)

    actual fun listFiles(): Array<WorkspaceFile>? = directoryEntries(pathname)?.map { resolve(it) }?.toTypedArray()
}

internal expect fun directoryEntries(pathname: String): List<String>?
internal expect fun currentDirectory(): String

internal actual val WorkspaceFile.name get() = pathname.substringAfterLast('/')
internal actual val WorkspaceFile.parentFile get() = WorkspaceFile(pathname.substringBeforeLast('/', ".").ifEmpty { "/" })
internal actual val WorkspaceFile.isAbsolute get() = pathname.startsWith('/')
internal actual val WorkspaceFile.absolutePathString get() = if (isAbsolute) pathname else "${currentDirectory()}/$pathname"

private fun WorkspaceFile.kind(follow: Boolean = true): Int? = memScoped {
    val info = alloc<stat>()
    val result = if (follow) stat(pathname, info.ptr) else lstat(pathname, info.ptr)
    if (result == 0) info.st_mode.toInt() and S_IFMT else null
}

@InternalToolsApi
actual val WorkspaceFile.isDirectory get() = kind() == S_IFDIR

@InternalToolsApi
actual val WorkspaceFile.isFile get() = kind() == S_IFREG

internal actual fun WorkspaceFile.isSymbolicLink() = kind(follow = false) == S_IFLNK

@InternalToolsApi
actual fun WorkspaceFile.resolve(child: String) = if (child.startsWith('/')) WorkspaceFile(child) else WorkspaceFile("${pathname.trimEnd('/')}/$child")

@InternalToolsApi
actual fun WorkspaceFile.absoluteNormalized() = normalize()

internal actual fun WorkspaceFile.normalize(): WorkspaceFile {
    val parts = ArrayDeque<String>()
    absolutePathString.split('/').forEach {
        when (it) {
            "", "." -> Unit
            ".." -> parts.removeLastOrNull()
            else -> parts.addLast(it)
        }
    }
    return WorkspaceFile(parts.joinToString("/", prefix = "/"))
}

internal actual val WorkspaceFile.canonicalFile: WorkspaceFile
    get() {
        val resolved = realpath(absolutePathString, null)
        if (resolved == null) {
            if (errno != ENOENT || isSymbolicLink()) throw WorkspaceFailure(pathname)
            return parentFile.canonicalFile.resolve(name).normalize()
        }
        return try {
            WorkspaceFile(resolved.toKString())
        } finally {
            free(resolved)
        }
    }

internal actual fun WorkspaceFile.startsWith(root: WorkspaceFile) = pathname == root.pathname || pathname.startsWith(root.pathname.trimEnd('/') + "/")
internal actual fun WorkspaceFile.relativePathFrom(root: WorkspaceFile) = normalize().pathname.removePrefix(root.normalize().pathname.trimEnd('/') + "/")

internal inline fun <T> WorkspaceFile.access(operation: () -> T): T = try {
    operation()
} catch (_: IOException) {
    throw WorkspaceFailure(pathname)
}

@InternalToolsApi
actual fun WorkspaceFile.readText(): String = access {
    FileSystem.SYSTEM.read(pathname.toPath()) { readByteArray().decodeToString() }
}

internal actual fun fieldPattern(pattern: String) = Regex(pattern)
