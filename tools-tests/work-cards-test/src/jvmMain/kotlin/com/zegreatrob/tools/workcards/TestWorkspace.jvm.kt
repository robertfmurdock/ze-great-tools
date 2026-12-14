package com.zegreatrob.tools.workcards

import java.io.File
import java.nio.file.Files

actual fun TestWorkspace.mkdirs() {
    File(path).mkdirs()
}

actual fun TestWorkspace.writeText(content: String) {
    val file = File(path)
    file.parentFile.mkdirs()
    file.writeText(content)
}

actual fun TestWorkspace.linkTo(target: TestWorkspace) {
    Files.createSymbolicLink(File(path).toPath(), File(target.path).toPath())
}

actual fun TestWorkspace.readText(): String = File(path).readText()
