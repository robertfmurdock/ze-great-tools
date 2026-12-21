@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.launch.launchProcess
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.posix.EINTR
import platform.posix.FILE
import platform.posix.SEEK_END
import platform.posix.SIGKILL
import platform.posix.WNOHANG
import platform.posix.X_OK
import platform.posix.access
import platform.posix.errno
import platform.posix.fclose
import platform.posix.fileno
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import platform.posix.kill
import platform.posix.rewind
import platform.posix.tmpfile
import platform.posix.usleep
import platform.posix.waitpid
import kotlin.time.TimeSource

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
    fun failure(): Nothing = throw ProcessError(1, "Cannot launch process in $workingDirectory", args.joinToString(" "))
    if (access(workingDirectory, X_OK) != 0) failure()
    return withTempFile { output ->
        withTempFile { errors ->
            val command = listOf("env", "-C", workingDirectory, "--") + env.map { (key, value) -> "$key=$value" } + args
            val status = memScoped {
                val argv = allocArrayOf(command.map { it.cstr.ptr } + listOf(null))
                val pid = launchProcess(argv, fileno(output), fileno(errors), if (timeoutMillis != null) 1 else 0)
                if (pid < 0) failure()
                val result = alloc<IntVar>()
                val start = TimeSource.Monotonic.markNow()
                val options = if (timeoutMillis == null) 0 else WNOHANG
                var waited = waitpid(pid, result.ptr, options)
                while (waited != pid) {
                    if (waited < 0 && errno != EINTR) failure()
                    if (timeoutMillis != null && start.elapsedNow().inWholeMilliseconds >= timeoutMillis) {
                        kill(-pid, SIGKILL)
                        while (waitpid(pid, result.ptr, 0) < 0) if (errno != EINTR) failure()
                        throw PublisherTimeout()
                    }
                    usleep(5000u)
                    waited = waitpid(pid, result.ptr, options)
                }
                val signal = result.value and 127
                if (signal == 0) result.value shr 8 else 128 + signal
            }
            ProcessOutput(status, output.readText(), errors.readText())
        }
    }
}

private inline fun <T> withTempFile(block: (CPointer<FILE>) -> T): T {
    val file = checkNotNull(tmpfile())
    try {
        return block(file)
    } finally {
        fclose(file)
    }
}

private fun CPointer<FILE>.readText(): String {
    check(fseek(this, 0, SEEK_END) == 0)
    val size = ftell(this)
    require(size in 0..Int.MAX_VALUE.toLong())
    rewind(this)
    if (size == 0L) return ""
    val bytes = ByteArray(size.toInt())
    bytes.usePinned { check(fread(it.addressOf(0), 1u, size.toULong(), this) == size.toULong()) }
    return bytes.decodeToString()
}
