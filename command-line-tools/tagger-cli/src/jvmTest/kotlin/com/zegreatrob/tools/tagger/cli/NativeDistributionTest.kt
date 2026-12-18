package com.zegreatrob.tools.tagger.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.test.git.initializeGitRepo
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory
import kotlin.test.Test

class NativeDistributionTest {
    @Test
    fun checksumMatchesDownload() = setup(object {
        val name = "tagger-${System.getenv("EXPECTED_VERSION")}-macos-arm64.zip"
        val archive = File("build/distributions", name)
    }) exercise {
        File("build/checksums", "$name.sha256").readText().trim()
    } verify { checksum ->
        checksum.assertIsEqualTo(MessageDigest.getInstance("SHA-256").digest(archive.readBytes()).toHexString())
    }

    @Test
    fun relocatedCommandReportsReleaseVersion() = compare("--version") {
        output.trim().assertIsEqualTo("tagger version ${System.getenv("EXPECTED_VERSION")}")
    }

    @Test
    fun relocatedHelp() = compare("--help") { output.contains("calculate-version").assertIsEqualTo(true) }

    @Test
    fun relocatedGuide() = compare("guide") { output.isNotBlank().assertIsEqualTo(true) }

    @Test
    fun annotatedHistoryWithLargeBodyAndLiteralTrace() = compare(
        "--show-commands",
        "calculate-version",
        "--format=json",
        "--release-branch=master",
        arrange = {
            resolve(".tagger").writeText("""{"releaseBranch":"other"}""")
            initializeGitRepo(
                absolutePath,
                addFileNames = setOf(".tagger"),
                commits = listOf("initial", "[minor] café\n\n" + "é".repeat(40000)),
                initialTag = "1.0.0",
            )
        },
    ) {
        output.contains("\"1.1.0\"").assertIsEqualTo(true)
        errors.contains("%n").assertIsEqualTo(true)
    }

    @Test
    fun invalidSettings() = compare(
        "calculate-version",
        status = 1,
        arrange = { resolve(".tagger").writeText("{") },
    ) { errors.isNotBlank().assertIsEqualTo(true) }

    @Test
    fun missingDirectory() = compare("calculate-version", "missing", status = 1, matchErrors = false) {
        errors.contains("Cannot launch process in missing").assertIsEqualTo(true)
    }

    @Test
    fun mergesSettingsLikeJvm() = setup(object {
        val workspace = createTempDirectory("settings é ").toFile().canonicalFile
        val file = workspace.resolve(".tagger")
        val initial = """{"releaseBranch":"café"}"""
        val args = arrayOf("generate-settings-file", "--file", "--merge=true")
        val expected = run {
            file.writeText(initial)
            workspace.runCommand(File("build/install/tagger-cli-jvm/bin/tagger").absolutePath, args)
            file.readText().also { file.writeText(initial) }
        }
    }) exercise {
        workspace.runCommand(System.getProperty("nativeCommand"), args, native = true)
    } verifyAnd { result ->
        result.status.assertIsEqualTo(0)
        file.readText().assertIsEqualTo(expected)
        expected.contains("café").assertIsEqualTo(true)
        expected.contains("implicitPatch").assertIsEqualTo(true)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun pushesAnnotatedTagToLocalOrigin() = setup(object {
        val root = createTempDirectory("local origin é ").toFile().canonicalFile
        val origin = root.resolve("origin").apply { mkdir() }
        val workspace = root.resolve("work").apply { mkdir() }
        val head = run {
            runProcess(listOf("git", "init", "--bare"), origin.path)
            initializeGitRepo(workspace.path, origin.path, emptySet(), listOf("initial")).headCommitId()
        }
    }) exercise {
        workspace.runCommand(
            System.getProperty("nativeCommand"),
            arrayOf("tag", "--version=1.0.0", "--release-branch=master", "--user-name=Test", "--user-email=test@example.org"),
            native = true,
        )
    } verifyAnd { result ->
        result.status.assertIsEqualTo(0, result.toString())
        runProcess(listOf("git", "cat-file", "-t", "1.0.0"), origin.path).trim().assertIsEqualTo("tag")
        runProcess(listOf("git", "rev-parse", "1.0.0^{}"), origin.path).trim().assertIsEqualTo(head)
    } teardown {
        root.deleteRecursively()
    }

    private fun compare(
        vararg args: String,
        status: Int = 0,
        matchErrors: Boolean = true,
        arrange: File.() -> Unit = {},
        verifyResult: Result.() -> Unit,
    ) = setup(object {
        val workspace = createTempDirectory("tagger é ").toFile().canonicalFile.apply(arrange)
        val expected = workspace.runCommand(File("build/install/tagger-cli-jvm/bin/tagger").absolutePath, args)
    }) exercise {
        workspace.runCommand(System.getProperty("nativeCommand"), args, native = true)
    } verifyAnd { result ->
        result.status.assertIsEqualTo(status, result.toString())
        result.status.assertIsEqualTo(expected.status)
        result.output.assertIsEqualTo(expected.output)
        if (matchErrors) result.errors.assertIsEqualTo(expected.errors)
        result.verifyResult()
    } teardown {
        workspace.deleteRecursively()
    }

    private data class Result(val status: Int, val output: String, val errors: String)

    private fun File.runCommand(command: String, args: Array<out String>, native: Boolean = false): Result {
        val stdout = File.createTempFile("stdout", ".txt")
        val stderr = File.createTempFile("stderr", ".txt")
        val bin = createTempDirectory("git only ")
        try {
            val builder = ProcessBuilder(command, *args).directory(this).redirectOutput(stdout).redirectError(stderr)
            builder.environment()["PWD"] = absolutePath
            if (native) {
                Files.createSymbolicLink(bin.resolve("git"), File("/usr/bin/git").toPath())
                builder.environment()["PATH"] = bin.toString()
                builder.environment().remove("JAVA_HOME")
            }
            val process = builder.start()
            if (!process.waitFor(30, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                throw AssertionError("Timed out running $command")
            }
            return Result(process.exitValue(), stdout.readText(), stderr.readText())
        } finally {
            bin.toFile().deleteRecursively()
            stdout.delete()
            stderr.delete()
        }
    }
}
