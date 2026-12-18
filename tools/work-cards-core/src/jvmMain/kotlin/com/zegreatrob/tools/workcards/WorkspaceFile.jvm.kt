package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi
import java.nio.file.Files
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.CREATE_NEW
import kotlin.io.normalize as normalizeFile
import kotlin.io.readText as readFileText
import kotlin.io.resolve as resolveFile
import kotlin.io.startsWith as startsWithFile

actual typealias WorkspaceFile = java.io.File
internal actual typealias WorkspaceFailure = java.io.IOException

internal actual val WorkspaceFile.name get() = getName()
internal actual val WorkspaceFile.parentFile get() = getParentFile()
internal actual val WorkspaceFile.canonicalFile get() = getCanonicalFile()
internal actual val WorkspaceFile.isAbsolute get() = isAbsolute()

@InternalToolsApi
actual val WorkspaceFile.isDirectory get() = isDirectory()
internal actual fun WorkspaceFile.isSymbolicLink() = Files.isSymbolicLink(toPath())
internal actual fun WorkspaceFile.normalize() = normalizeFile()
internal actual fun WorkspaceFile.startsWith(root: WorkspaceFile) = startsWithFile(root)
internal actual fun WorkspaceFile.relativePathFrom(root: WorkspaceFile) = relativeTo(root).invariantSeparatorsPath

@InternalToolsApi
actual fun WorkspaceFile.resolve(child: String) = resolveFile(child)

@InternalToolsApi
actual fun WorkspaceFile.absoluteNormalized() = absoluteFile.normalizeFile()

@InternalToolsApi
actual val WorkspaceFile.isFile get() = isFile()

@InternalToolsApi
actual fun WorkspaceFile.readText() = readFileText()

internal actual fun WorkspaceFile.createSkillFile(markdown: String) {
    Files.createDirectories(parentFile.toPath())
    Files.writeString(toPath(), markdown, CREATE_NEW)
}

internal actual fun WorkspaceFile.replaceSkillFile(markdown: String) {
    val temporary = Files.createTempFile(parentFile.toPath(), "skill-", ".tmp")
    try {
        Files.writeString(temporary, markdown)
        Files.move(temporary, toPath(), REPLACE_EXISTING)
    } finally {
        Files.deleteIfExists(temporary)
    }
}
internal actual val WorkspaceFile.absolutePathString get() = absolutePath
