package com.zegreatrob.tools.workcards

@JsModule("node:fs")
@JsNonModule
private external val fs: dynamic

@JsModule("node:path")
@JsNonModule
private external val paths: dynamic

internal class ReadFailure(cause: Throwable) : Exception(cause)

data class WorkspaceFile(private val path: String) : Comparable<WorkspaceFile> {
    val name: String get() = paths.basename(path)
    val extension get() = name.substringAfterLast('.', "")
    val parentFile get() = WorkspaceFile(paths.dirname(path))
    val isAbsolute: Boolean get() = paths.isAbsolute(path)
    val absoluteFile get() = WorkspaceFile(paths.resolve(path))
    val invariantSeparatorsPath get() = path.replace(paths.sep as String, "/")
    val isFile: Boolean get() = stat()?.isFile() == true
    val isDirectory: Boolean get() = stat()?.isDirectory() == true
    val canonicalFile: WorkspaceFile get() = try {
        WorkspaceFile(fs.realpathSync.native(path))
    } catch (failure: Throwable) {
        if (failure.asDynamic().code != "ENOENT") throw ReadFailure(failure)
        parentFile.canonicalFile.resolve(name).normalize()
    }

    private fun stat(): dynamic = runCatching { fs.statSync(path) }.getOrNull()
    fun isSymbolicLink(): Boolean = runCatching { fs.lstatSync(path).isSymbolicLink() == true }.getOrDefault(false)
    fun resolve(child: String) = if (paths.isAbsolute(child) as Boolean) WorkspaceFile(child) else WorkspaceFile("$path${paths.sep}$child")
    fun normalize() = WorkspaceFile(paths.resolve(path))
    fun relativeTo(root: WorkspaceFile) = WorkspaceFile(paths.relative(root.path, path))
    fun startsWith(root: WorkspaceFile): Boolean {
        val relative = relativeTo(root)
        return !relative.isAbsolute && relative.path != ".." && !relative.invariantSeparatorsPath.startsWith("../")
    }

    fun listFiles(): Array<WorkspaceFile>? = runCatching {
        fs.readdirSync(path).unsafeCast<Array<String>>().map(::resolve).toTypedArray()
    }.getOrNull()

    fun readText(): String = try {
        fs.readFileSync(path, "utf8")
    } catch (failure: Throwable) {
        throw ReadFailure(failure)
    }

    fun readLines(): List<String> {
        val lines = readText().lines()
        return if (lines.last().isEmpty()) lines.dropLast(1) else lines
    }

    override fun compareTo(other: WorkspaceFile) = path.compareTo(other.path)
}
