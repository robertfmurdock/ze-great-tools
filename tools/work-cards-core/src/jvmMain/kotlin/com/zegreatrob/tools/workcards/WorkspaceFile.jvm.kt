package com.zegreatrob.tools.workcards

import java.nio.file.Files
import kotlin.io.normalize as normalizeFile
import kotlin.io.readText as readFileText
import kotlin.io.resolve as resolveFile
import kotlin.io.startsWith as startsWithFile

actual typealias WorkspaceFile = java.io.File
internal actual typealias ReadFailure = java.io.IOException

internal actual val WorkspaceFile.name get() = getName()
internal actual val WorkspaceFile.parentFile get() = getParentFile()
internal actual val WorkspaceFile.canonicalFile get() = getCanonicalFile()
internal actual val WorkspaceFile.isAbsolute get() = isAbsolute()
actual val WorkspaceFile.isDirectory get() = isDirectory()
internal actual fun WorkspaceFile.isSymbolicLink() = Files.isSymbolicLink(toPath())
internal actual fun WorkspaceFile.normalize() = normalizeFile()
internal actual fun WorkspaceFile.startsWith(root: WorkspaceFile) = startsWithFile(root)
internal actual fun WorkspaceFile.relativePathFrom(root: WorkspaceFile) = relativeTo(root).invariantSeparatorsPath

actual fun WorkspaceFile.resolve(child: String) = resolveFile(child)
actual fun WorkspaceFile.absoluteNormalized() = absoluteFile.normalizeFile()
actual val WorkspaceFile.isFile get() = isFile()
actual fun WorkspaceFile.readText() = readFileText()
