@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

@JsModule("node:fs")
@JsNonModule
private external val fs: dynamic

@JsModule("node:path")
@JsNonModule
private external val paths: dynamic

internal actual class WorkspaceFailure(cause: Throwable) : Exception(cause)

actual data class WorkspaceFile actual constructor(internal val pathname: String) : Comparable<WorkspaceFile> {
    actual fun listFiles(): Array<WorkspaceFile>? = runCatching {
        fs.readdirSync(pathname).unsafeCast<Array<String>>().map(::resolve).toTypedArray()
    }.getOrNull()

    actual override fun compareTo(other: WorkspaceFile) = pathname.compareTo(other.pathname)
}

internal actual val WorkspaceFile.name: String get() = paths.basename(pathname)
internal actual val WorkspaceFile.parentFile get() = WorkspaceFile(paths.dirname(pathname))
internal actual val WorkspaceFile.isAbsolute: Boolean get() = paths.isAbsolute(pathname)

@InternalToolsApi
actual val WorkspaceFile.isDirectory: Boolean get() = stat()?.isDirectory() == true
internal actual val WorkspaceFile.canonicalFile: WorkspaceFile get() = try {
    WorkspaceFile(fs.realpathSync.native(pathname))
} catch (failure: Throwable) {
    if (failure.asDynamic().code != "ENOENT") throw WorkspaceFailure(failure)
    parentFile.canonicalFile.resolve(name).normalize()
}

private fun WorkspaceFile.stat(): dynamic = runCatching { fs.statSync(pathname) }.getOrNull()
internal actual fun WorkspaceFile.isSymbolicLink(): Boolean = runCatching { fs.lstatSync(pathname).isSymbolicLink() == true }.getOrDefault(false)
internal actual fun WorkspaceFile.normalize() = WorkspaceFile(paths.resolve(pathname))
internal actual fun WorkspaceFile.relativePathFrom(root: WorkspaceFile) = (paths.relative(root.pathname, pathname) as String).replace(paths.sep as String, "/")
internal actual fun WorkspaceFile.startsWith(root: WorkspaceFile): Boolean {
    val relative = relativePathFrom(root)
    return !WorkspaceFile(relative).isAbsolute && relative != ".." && !relative.startsWith("../")
}

@InternalToolsApi
actual fun WorkspaceFile.resolve(child: String) = if (paths.isAbsolute(child) as Boolean) WorkspaceFile(child) else WorkspaceFile("$pathname${paths.sep}$child")

@InternalToolsApi
actual fun WorkspaceFile.absoluteNormalized() = normalize()

@InternalToolsApi
actual val WorkspaceFile.isFile: Boolean get() = stat()?.isFile() == true

@InternalToolsApi
actual fun WorkspaceFile.readText(): String = fileOperation { fs.readFileSync(pathname, "utf8") }

private inline fun <T> fileOperation(block: () -> T): T = try {
    block()
} catch (failure: Throwable) {
    throw WorkspaceFailure(failure)
}

internal actual fun WorkspaceFile.createSkillFile(markdown: String): Unit = fileOperation {
    fs.mkdirSync(parentFile.pathname, kotlin.js.json("recursive" to true))
    fs.writeFileSync(pathname, markdown, kotlin.js.json("flag" to "wx"))
}

internal actual fun WorkspaceFile.replaceSkillFile(markdown: String): Unit = fileOperation {
    val directory = fs.mkdtempSync(parentFile.resolve(".skill-").pathname) as String
    val temporary = WorkspaceFile(directory).resolve("SKILL.md").pathname
    try {
        fs.writeFileSync(temporary, markdown, "utf8")
        fs.renameSync(temporary, pathname)
    } finally {
        fs.rmSync(directory, kotlin.js.json("recursive" to true, "force" to true))
    }
}
internal actual val WorkspaceFile.absolutePathString get() = pathname
