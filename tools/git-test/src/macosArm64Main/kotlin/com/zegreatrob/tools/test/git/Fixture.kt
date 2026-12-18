@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zegreatrob.tools.test.git

import kotlinx.cinterop.toKString
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.posix.getenv

actual fun createTempDirectory(): String {
    val directory = NSTemporaryDirectory() + NSUUID().UUIDString
    check(NSFileManager.defaultManager.createDirectoryAtPath(directory, false, null, null))
    return directory
}

actual fun removeDirectory(directoryPath: String) {
    check(NSFileManager.defaultManager.removeItemAtPath(directoryPath, null))
}

actual fun getEnvironmentVariable(name: String): String? = getenv(name)?.toKString()
