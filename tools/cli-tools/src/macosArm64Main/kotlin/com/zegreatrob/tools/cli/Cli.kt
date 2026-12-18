@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.cli

import com.github.ajalt.clikt.core.CliktError
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile

actual fun platformArgCorrection(args: Array<String>) = args

actual fun readFromFile(fileName: String): String? {
    if (!NSFileManager.defaultManager.fileExistsAtPath(fileName)) return null
    return NSString.stringWithContentsOfFile(fileName, NSUTF8StringEncoding, null)
        ?: throw CliktError("Cannot read $fileName as UTF-8")
}

actual fun String.writeToFile(outputFile: String) {
    if (!NSString.create(string = this).writeToFile(outputFile, true, NSUTF8StringEncoding, null)) {
        throw CliktError("Cannot write $outputFile")
    }
}

actual fun loadHelpResource(path: String): String {
    val directory = NSBundle.mainBundle.executablePath!!.substringBeforeLast('/')
    return readFromFile("$directory/$path") ?: error("Failed to load help resource: $path")
}
