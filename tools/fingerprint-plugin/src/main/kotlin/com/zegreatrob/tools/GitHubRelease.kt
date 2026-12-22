package com.zegreatrob.tools

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

internal fun interface ReleaseSource {
    fun read(name: String): File?
}

internal class GitHubRelease(private val tag: String, private val checkout: File, staging: File?) : ReleaseSource {
    private val directory: File

    init {
        require(tag != "unspecified" && tag.matches(Regex("[a-zA-Z0-9][a-zA-Z0-9._+-]*"))) { "Set a release version before using --github" }
        directory = staging ?: Files.createTempDirectory("fingerprint-").toFile()
        require(directory.list()?.isEmpty() == true) { "GitHub staging requires a fresh empty directory" }
    }

    override fun read(name: String): File? {
        repeat(2) {
            val part = directory.resolve("$name.${UUID.randomUUID()}.part")
            try {
                if (download(name, part) && part.isFile) {
                    return Files.move(part.toPath(), directory.resolve(name).toPath(), StandardCopyOption.ATOMIC_MOVE).toFile()
                }
            } catch (_: IOException) {
                // Transport and promotion errors share the same per-file retry budget.
            } finally {
                part.delete()
            }
        }
        println("$tag $name unavailable after two attempts")
        return null
    }

    private fun download(name: String, part: File): Boolean {
        val gh = System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .map { File(it, "gh") }.firstOrNull { it.isAbsolute && it.canExecute() } ?: return false
        val process = ProcessBuilder(gh.path, "release", "download", tag, "-p", name, "-O", part.path)
            .directory(checkout)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        return try {
            process.waitFor() == 0
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }
}
