@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi
import kotlinx.cinterop.readBytes
import platform.Foundation.NSFileHandle
import platform.Foundation.NSPipe
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTask
import platform.Foundation.currentDirectoryPath
import platform.Foundation.launchPath
import platform.Foundation.readDataToEndOfFile
import platform.Foundation.seekToFileOffset
import platform.darwin.DISPATCH_TIME_FOREVER
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait
import platform.posix.fclose
import platform.posix.fileno
import platform.posix.tmpfile

@InternalToolsApi
actual fun runProcess(args: List<String>, workingDirectory: String, env: Map<String, String>): String {
    val result = captureProcess(args, workingDirectory, env)
    if (result.status != 0) throw ProcessError(result.status, result.stderr, args.joinToString(" "))
    return result.stdout
}

@InternalToolsApi
data class ProcessOutput(val status: Int, val stdout: String, val stderr: String)

@InternalToolsApi
fun captureProcess(args: List<String>, workingDirectory: String, env: Map<String, String>): ProcessOutput {
    require(args.isNotEmpty() && args.first().isNotBlank())
    // Spool stderr separately so a full error pipe cannot block Git while draining stdout.
    val errors = checkNotNull(tmpfile())
    try {
        val stderr = NSFileHandle(fileDescriptor = fileno(errors), closeOnDealloc = false)
        val stdout = NSPipe()
        val finished = dispatch_semaphore_create(0)
        val process = NSTask().apply {
            launchPath = "/usr/bin/env"
            arguments = args
            environment = NSProcessInfo.processInfo.environment + env
            currentDirectoryPath = workingDirectory
            standardOutput = stdout
            standardError = stderr
            terminationHandler = { dispatch_semaphore_signal(finished) }
            if (!launchAndReturnError(null)) {
                throw ProcessError(1, "Cannot launch process in $workingDirectory", args.joinToString(" "))
            }
        }
        val output = stdout.fileHandleForReading.readText()
        dispatch_semaphore_wait(finished, DISPATCH_TIME_FOREVER)
        stderr.seekToFileOffset(0u)
        return ProcessOutput(process.terminationStatus, output, stderr.readText())
    } finally {
        fclose(errors)
    }
}

private fun NSFileHandle.readText() = readDataToEndOfFile().run { bytes?.readBytes(length.toInt())?.decodeToString().orEmpty() }
