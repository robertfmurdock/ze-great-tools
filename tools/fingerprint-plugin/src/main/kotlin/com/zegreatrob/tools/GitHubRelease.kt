package com.zegreatrob.tools

import com.zegreatrob.tools.archive.digest
import groovy.json.JsonSlurper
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

    fun verified(): ReleaseSource {
        val metadata = requireNotNull(gh("view", tag, "--json", "tagName,isDraft,assets")) { "Restore GitHub access to the published release $tag" }
        val release = JsonSlurper().parseText(metadata) as Map<*, *>
        require(release["tagName"] == tag && release["isDraft"] == false) { "Expected published release $tag" }
        val assets = (release["assets"] as List<*>).map { it as Map<*, *> }
        return ReleaseSource { name ->
            val asset = assets.singleOrNull { it["name"] == name }
            val file = read(name)
            require(file != null && asset?.get("state") == "uploaded" && asset["digest"] == "sha256:${file.digest()}") {
                "Restore the complete, original $name at $tag and retry"
            }
            file
        }
    }

    fun publishedRecord(): File {
        val record = publishedComparisonRecord()
        requireNotNull(read("delivery.tsv")) { "Missing delivery.tsv for $tag" }
        return record
    }

    fun publishedComparisonRecord(): File {
        val published = runCatching {
            gh("view", tag, "--json", "isDraft", "--jq", ".isDraft")?.trim() == "false"
        }.getOrDefault(false)
        require(published) { "Release $tag is not published or unavailable" }
        val record = requireNotNull(read("release.record")) { "Missing release.record for $tag" }
        require(record.readReleaseRecord().candidate == tag) { "Release record does not match $tag" }
        return record
    }

    private fun download(name: String, part: File) = gh("download", tag, "-p", name, "-O", part.path) != null

    private fun gh(vararg args: String): String? {
        val gh = System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .map { File(it, "gh") }.firstOrNull { it.isAbsolute && it.canExecute() } ?: return null
        val process = ProcessBuilder(gh.path, "release", *args)
            .directory(checkout)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        return try {
            process.inputStream.bufferedReader().use { it.readText() }.takeIf { process.waitFor() == 0 }
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }
}
