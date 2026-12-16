package com.zegreatrob.tools.workcards

expect class WorkspaceFile(pathname: String) : Comparable<WorkspaceFile> {
    override fun compareTo(other: WorkspaceFile): Int
    fun listFiles(): Array<WorkspaceFile>?
}

internal expect class WorkspaceFailure : Exception
internal expect val WorkspaceFile.name: String
internal expect val WorkspaceFile.parentFile: WorkspaceFile
internal expect val WorkspaceFile.canonicalFile: WorkspaceFile
internal expect val WorkspaceFile.isAbsolute: Boolean
expect val WorkspaceFile.isDirectory: Boolean
internal expect fun WorkspaceFile.isSymbolicLink(): Boolean
internal expect fun WorkspaceFile.normalize(): WorkspaceFile
internal expect fun WorkspaceFile.startsWith(root: WorkspaceFile): Boolean
internal expect fun WorkspaceFile.relativePathFrom(root: WorkspaceFile): String

expect fun WorkspaceFile.resolve(child: String): WorkspaceFile
expect fun WorkspaceFile.absoluteNormalized(): WorkspaceFile
expect val WorkspaceFile.isFile: Boolean
expect fun WorkspaceFile.readText(): String

internal fun WorkspaceFile.readLines(): List<String> {
    val lines = readText().lines()
    return if (lines.last().isEmpty()) lines.dropLast(1) else lines
}

internal expect fun WorkspaceFile.createSkillFile(markdown: String)
internal expect fun WorkspaceFile.replaceSkillFile(markdown: String)
internal expect val WorkspaceFile.absolutePathString: String
