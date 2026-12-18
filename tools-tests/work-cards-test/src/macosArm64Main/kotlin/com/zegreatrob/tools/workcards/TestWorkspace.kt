@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.workcards

import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.symlink

actual fun TestWorkspace.mkdirs() {
    check(NSFileManager.defaultManager.createDirectoryAtPath(path, true, null, null))
}

actual fun TestWorkspace.writeText(content: String) {
    parentFile.mkdirs()
    check(NSString.create(string = content).writeToFile(path, true, NSUTF8StringEncoding, null))
}

actual fun TestWorkspace.linkTo(target: TestWorkspace) {
    check(symlink(target.path, path) == 0)
}

actual fun TestWorkspace.readText() = checkNotNull(NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null))
