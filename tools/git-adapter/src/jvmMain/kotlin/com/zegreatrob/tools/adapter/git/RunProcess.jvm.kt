package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi
import java.io.File
import java.nio.charset.Charset
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.concurrent.thread

@InternalToolsApi
actual fun runProcess(args: List<String>, workingDirectory: String, env: Map<String, String>): String {
    require(args.isNotEmpty()) { "Cannot run process with empty arguments list" }
    val program = args.first()
    require(program.isNotBlank()) { "Executable program name cannot be blank" }
    val process = ProcessBuilder(args)
        .also { it.environment().putAll(env) }
        .directory(File(workingDirectory))
        .start()
    val outputText = process.inputStream.readAllBytes().toString(Charset.defaultCharset())
    val error = process.errorStream.readAllBytes().toString(Charset.defaultCharset())
    process.waitFor()
    if (process.exitValue() != 0) {
        throw ProcessError(
            exitCode = process.exitValue(),
            stderr = error,
            command = args.joinToString(" "),
        )
    }
    return outputText
}

internal actual fun runPublisher(args: List<String>, directory: String, env: Map<String, String>, timeoutMillis: Int): String {
    val process = ProcessBuilder(args)
        .directory(File(directory))
        .also { it.environment().putAll(env) }
        .start()
    process.outputStream.close()
    val output = FutureTask { process.inputStream.bufferedReader().use { it.readText() } }
    val errors = FutureTask { process.errorStream.bufferedReader().use { it.readText() } }
    thread(isDaemon = true) { output.run() }
    thread(isDaemon = true) { errors.run() }
    val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis.toLong())
    try {
        if (!process.waitFor(timeoutMillis.toLong(), TimeUnit.MILLISECONDS)) throw PublisherTimeout()
        val stderr = errors.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)
        if (process.exitValue() != 0) throw ProcessError(process.exitValue(), stderr, args.joinToString(" "))
        return output.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)
    } catch (_: TimeoutException) {
        throw PublisherTimeout()
    } finally {
        if (process.isAlive) {
            runCatching { process.descendants().forEach { it.destroyForcibly() } }
            process.destroyForcibly()
        }
    }
}
