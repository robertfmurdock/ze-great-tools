package com.zegreatrob.tools.workcards

import okio.FileSystem
import okio.Path.Companion.toPath

actual fun TestWorkspace.mkdirs() = FileSystem.SYSTEM.createDirectories(path.toPath())

actual fun TestWorkspace.writeText(content: String) {
    parentFile.mkdirs()
    FileSystem.SYSTEM.write(path.toPath()) { writeUtf8(content) }
}

actual fun TestWorkspace.linkTo(target: TestWorkspace) = FileSystem.SYSTEM.createSymlink(path.toPath(), target.path.toPath())

actual fun TestWorkspace.readText() = FileSystem.SYSTEM.read(path.toPath()) { readUtf8() }
