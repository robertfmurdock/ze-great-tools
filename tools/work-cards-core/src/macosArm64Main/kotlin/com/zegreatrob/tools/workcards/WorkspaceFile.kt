@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSDataWritingWithoutOverwriting
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.precomposedStringWithCanonicalMapping
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile

private val files get() = NSFileManager.defaultManager

internal actual fun currentDirectory() = files.currentDirectoryPath

internal actual fun directoryEntries(pathname: String) = files.contentsOfDirectoryAtPath(pathname, null)
    ?.map { NSString.create(string = it as String).precomposedStringWithCanonicalMapping }

@InternalToolsApi
actual fun WorkspaceFile.readText(): String = NSString.stringWithContentsOfFile(pathname, NSUTF8StringEncoding, null)
    ?: throw WorkspaceFailure(pathname)

internal actual fun WorkspaceFile.createSkillFile(markdown: String) {
    if (!files.createDirectoryAtPath(parentFile.pathname, true, null, null)) throw WorkspaceFailure(parentFile.pathname)
    writeSkill(markdown, NSDataWritingWithoutOverwriting)
}

internal actual fun WorkspaceFile.replaceSkillFile(markdown: String) = writeSkill(markdown, NSDataWritingAtomic)

private fun WorkspaceFile.writeSkill(markdown: String, options: ULong) {
    val data = NSString.create(string = markdown).dataUsingEncoding(NSUTF8StringEncoding)
    if (data?.writeToFile(pathname, options, null) != true) throw WorkspaceFailure(pathname)
}
