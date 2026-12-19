package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import kotlin.uuid.Uuid

private val files = FileSystem.SYSTEM

internal actual fun currentDirectory() = files.canonicalize(".".toPath()).toString()

internal actual fun directoryEntries(pathname: String) = files.listOrNull(pathname.toPath())?.map { it.name }

private inline fun <T> WorkspaceFile.access(operation: () -> T): T = try {
    operation()
} catch (_: IOException) {
    throw WorkspaceFailure(pathname)
}

@InternalToolsApi
actual fun WorkspaceFile.readText(): String = access {
    files.read(pathname.toPath()) { readByteArray().decodeToString(throwOnInvalidSequence = true) }
}

internal actual fun WorkspaceFile.createSkillFile(markdown: String) = access {
    files.createDirectories(parentFile.pathname.toPath())
    files.write(pathname.toPath(), mustCreate = true) { writeUtf8(markdown) }
    Unit
}

internal actual fun WorkspaceFile.replaceSkillFile(markdown: String) = access {
    val temp = parentFile.pathname.toPath() / Uuid.random().toString()
    try {
        files.write(temp, mustCreate = true) { writeUtf8(markdown) }
        files.atomicMove(temp, pathname.toPath())
    } finally {
        files.delete(temp)
    }
}
