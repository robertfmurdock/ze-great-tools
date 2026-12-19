package com.zegreatrob.tools.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory
import kotlin.test.Test

abstract class NativeArchiveSpec(private val command: String) {
    protected enum class Runtime(val property: String) {
        JVM("jvmCommand"),
        NATIVE("nativeCommand"),
    }

    @Test
    fun checksumMatchesDownload() = setup(object {
        val name = "$command-${System.getenv("EXPECTED_VERSION")}-macos-arm64.zip"
        val archive = File("build/distributions", name)
    }) exercise {
        File("build/checksums", "$name.sha256").readText().trim()
    } verify { checksum ->
        checksum.assertIsEqualTo(MessageDigest.getInstance("SHA-256").digest(archive.readBytes()).toHexString())
    }

    @Test
    fun relocatedCommandReportsReleaseVersion() = compare("--version") {
        output.trim().assertIsEqualTo("$command version ${System.getenv("EXPECTED_VERSION")}")
    }

    protected fun compare(
        vararg args: String,
        status: Int = 0,
        matchErrors: Boolean = true,
        arrange: File.() -> Unit = {},
        verifyResult: Result.() -> Unit,
    ) = setup(object {
        val workspace = createTempDirectory("$command é ").toFile().canonicalFile.apply(arrange)
        val expected = workspace.runCommand(Runtime.JVM, args)
    }) exercise {
        workspace.runCommand(Runtime.NATIVE, args)
    } verifyAnd { result ->
        result.status.assertIsEqualTo(status, result.toString())
        result.status.assertIsEqualTo(expected.status)
        result.output.assertIsEqualTo(expected.output)
        if (matchErrors) result.errors.assertIsEqualTo(expected.errors)
        result.verifyResult()
    } teardown {
        workspace.deleteRecursively()
    }

    protected data class Result(val status: Int, val output: String, val errors: String)

    protected fun File.runCommand(runtime: Runtime, args: Array<out String>): Result {
        val executable = checkNotNull(System.getProperty(runtime.property)) { "Missing ${runtime.property}" }
        val stdout = File.createTempFile("stdout", ".txt")
        val stderr = File.createTempFile("stderr", ".txt")
        val bin = createTempDirectory("git only ")
        try {
            val builder = ProcessBuilder(executable, *args).directory(this).redirectOutput(stdout).redirectError(stderr)
            builder.environment()["PWD"] = absolutePath
            if (runtime == Runtime.NATIVE) {
                Files.createSymbolicLink(bin.resolve("git"), File("/usr/bin/git").toPath())
                builder.environment()["PATH"] = bin.toString()
                builder.environment().remove("JAVA_HOME")
            }
            val process = builder.start()
            if (!process.waitFor(30, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                throw AssertionError("Timed out running $executable")
            }
            return Result(process.exitValue(), stdout.readText(), stderr.readText())
        } finally {
            bin.toFile().deleteRecursively()
            stdout.delete()
            stderr.delete()
        }
    }
}
