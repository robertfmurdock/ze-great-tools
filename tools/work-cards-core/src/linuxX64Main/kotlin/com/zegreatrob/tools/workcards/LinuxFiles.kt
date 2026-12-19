package com.zegreatrob.tools.workcards

import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.uuid.Uuid

private val files = FileSystem.SYSTEM

internal actual fun currentDirectory() = files.canonicalize(".".toPath()).toString()

internal actual fun directoryEntries(pathname: String) = files.listOrNull(pathname.toPath())?.map { it.name }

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
