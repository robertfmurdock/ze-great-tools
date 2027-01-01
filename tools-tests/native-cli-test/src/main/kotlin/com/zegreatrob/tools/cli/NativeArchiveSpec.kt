package com.zegreatrob.tools.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test

abstract class NativeArchiveSpec(private val command: String) {
    protected val workspace = createTempDirectory("$command é ").toFile().canonicalFile

    @AfterTest
    fun removeWorkspace() {
        workspace.deleteRecursively()
    }

    protected enum class Runtime(val property: String) {
        JVM("jvmCommand"),
        NATIVE("nativeCommand"),
    }

    private val version = checkNotNull(System.getProperty("packageVersion"))
    private val archiveVersion = if (version == "unspecified") "" else "-$version"

    @Test
    fun checksumMatchesDownload() {
        val platform = if (System.getProperty("os.name") == "Linux") "linux-x64" else "macos-arm64"
        verifyDownload("$command$archiveVersion-$platform.zip", "native")
    }

    @Test
    fun jvmChecksumMatchesDownloadAlongsideNativePackage() {
        val name = if (command == "work-cards") "work-cards$archiveVersion.zip" else "$command-cli$archiveVersion-jvm.zip"
        verifyDownload(name, "jvm")
    }

    private fun verifyDownload(name: String, runtime: String) = setup(object {
        val archive = File(System.getProperty("${runtime}Archive"))
        val digest = File(System.getProperty("${runtime}Checksum"))
    }) exercise {
        digest.readText().trim()
    } verify { checksum ->
        archive.name.assertIsEqualTo(name)
        digest.name.assertIsEqualTo("$name.sha256")
        checksum.assertIsEqualTo(MessageDigest.getInstance("SHA-256").digest(archive.readBytes()).toHexString())
    }

    @Test
    fun relocatedCommandReportsReleaseVersion() = setup(workspace) exercise {
        runJvmAndNative("--version")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.trim().assertIsEqualTo("$command version $version")
    }

    protected fun File.runJvmAndNative(vararg args: String) = Runs(
        jvm = runCommand(Runtime.JVM, args),
        native = runCommand(Runtime.NATIVE, args),
    )

    protected data class Runs(val jvm: Result, val native: Result) {
        fun assertSuccessMatchingJvm() {
            native.status.assertIsEqualTo(0, native.toString())
            native.assertIsEqualTo(jvm)
        }

        fun assertSameFailureStatusAndStdout() {
            native.status.assertIsEqualTo(1, native.toString())
            native.status.assertIsEqualTo(jvm.status)
            native.output.assertIsEqualTo(jvm.output)
        }
    }

    protected fun File.captureJvmFileAndRestoreOriginal(args: Array<String>): ByteArray {
        val original = if (exists()) readBytes() else null
        val baseline = workspace.runCommand(Runtime.JVM, args)
        check(baseline.status == 0) { baseline.toString() }
        val output = readBytes()
        if (original == null) check(delete()) else writeBytes(original)
        return output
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
