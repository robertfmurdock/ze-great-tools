@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zegreatrob.tools.test.git

import kotlinx.cinterop.toKString
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.posix.getenv
import kotlin.uuid.Uuid

actual fun createTempDirectory(): String {
    val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / Uuid.random().toString()
    FileSystem.SYSTEM.createDirectory(directory, mustCreate = true)
    return directory.toString()
}

actual fun removeDirectory(directoryPath: String) = FileSystem.SYSTEM.deleteRecursively(directoryPath.toPath())

actual fun getEnvironmentVariable(name: String): String? = getenv(name)?.toKString()
