@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi
import kotlinx.cinterop.readBytes
import platform.Foundation.NSFileHandle
import platform.Foundation.NSFileManager
import platform.Foundation.NSPipe
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTask
import platform.Foundation.closeFile
import platform.Foundation.currentDirectoryPath
import platform.Foundation.fileHandleWithNullDevice
import platform.Foundation.launchPath
import platform.Foundation.readDataToEndOfFile
import platform.Foundation.seekToFileOffset
import platform.darwin.DISPATCH_TIME_FOREVER
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait
import platform.darwin.dispatch_time
import platform.posix.SIGKILL
import platform.posix.fclose
import platform.posix.fileno
import platform.posix.getpgid
import platform.posix.kill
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
fun captureProcess(args: List<String>, workingDirectory: String, env: Map<String, String>): ProcessOutput = capture(args, workingDirectory, env, null)

internal actual fun runPublisher(args: List<String>, directory: String, env: Map<String, String>, timeoutMillis: Int): String {
    val result = capture(args, directory, env, timeoutMillis)
    if (result.status != 0) throw ProcessError(result.status, result.stderr, args.joinToString(" "))
    return result.stdout
}

private fun capture(args: List<String>, workingDirectory: String, env: Map<String, String>, timeoutMillis: Int?): ProcessOutput {
    require(args.isNotEmpty() && args.first().isNotBlank())
    val environment = NSProcessInfo.processInfo.environment + env
    if (args.first() == "git") {
        val git = gitExecutable(environment["PATH"] as? String)
        if (git != null) launch(git, args.drop(1), workingDirectory, environment, timeoutMillis)?.let { return it }
    }
    return launch("/usr/bin/env", args, workingDirectory, environment, timeoutMillis)
        ?: throw ProcessError(1, "Cannot launch process in $workingDirectory", args.joinToString(" "))
}

// Avoid a second exec for Git. Leave relative PATH entries and failed launches to env in the child directory.
private fun gitExecutable(path: String?): String? = path
    ?.splitToSequence(':')
    ?.takeWhile { it.startsWith('/') }
    ?.map { "$it/git" }
    ?.firstOrNull { NSFileManager.defaultManager.isExecutableFileAtPath(it) }

private fun launch(executable: String, args: List<String>, workingDirectory: String, env: Map<Any?, *>, timeoutMillis: Int?): ProcessOutput? {
    // Spool stderr separately so a full error pipe cannot block Git while draining stdout.
    val errors = checkNotNull(tmpfile())
    val stdout = NSPipe()
    val spool = if (timeoutMillis != null) tmpfile() else null
    try {
        val file = timeoutMillis?.let { NSFileHandle(fileDescriptor = fileno(checkNotNull(spool)), closeOnDealloc = false) }
        val stderr = NSFileHandle(fileDescriptor = fileno(errors), closeOnDealloc = false)
        val finished = dispatch_semaphore_create(0)
        val process = NSTask().apply {
            launchPath = executable
            arguments = args
            environment = env
            currentDirectoryPath = workingDirectory
            if (timeoutMillis != null) standardInput = NSFileHandle.fileHandleWithNullDevice
            standardOutput = file ?: stdout
            standardError = stderr
            terminationHandler = { dispatch_semaphore_signal(finished) }
            if (!launchAndReturnError(null)) return null
        }
        // A blocking pipe read would bypass the deadline when a transport holds stdout open.
        val piped = if (file == null) stdout.fileHandleForReading.readText() else null
        val deadline = timeoutMillis?.let { dispatch_time(0u, it * 1_000_000L) } ?: DISPATCH_TIME_FOREVER
        if (dispatch_semaphore_wait(finished, deadline) != 0L) {
            val pid = process.processIdentifier
            if (pid > 0 && process.running) kill(if (getpgid(pid) == pid) -pid else pid, SIGKILL)
            throw PublisherTimeout()
        }
        file?.seekToFileOffset(0u)
        val output = piped ?: checkNotNull(file).readText()
        stderr.seekToFileOffset(0u)
        return ProcessOutput(process.terminationStatus, output, stderr.readText())
    } finally {
        stdout.fileHandleForReading.closeFile()
        stdout.fileHandleForWriting.closeFile()
        if (spool != null) fclose(spool)
        fclose(errors)
    }
}

private fun NSFileHandle.readText() = readDataToEndOfFile().run { bytes?.readBytes(length.toInt())?.decodeToString().orEmpty() }
