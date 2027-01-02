package com.zegreatrob.tools.tagger

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.gradle.api.GradleException
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.security.MessageDigest

private val json = Json { ignoreUnknownKeys = true }

@Serializable
private data class Release(val databaseId: Long, val tagName: String, val isDraft: Boolean, val body: String? = null)

@Serializable
private data class Asset(val id: Long, val name: String, val state: String, val size: Long, val digest: String? = null)

@Serializable
private data class GitObject(val type: String, val sha: String)

@Serializable
private data class Reference(val `object`: GitObject)

@Serializable
private data class Attempt(val repository: String, val release: Long, val tag: String, val commit: String, val hashes: Map<String, String>, val notesDigest: String? = null)

internal class VerifiedGithubRelease(
    private val tag: String,
    private val settings: ReleaseVerification,
    files: Set<File>,
    private val notes: String?,
    private val requireDigests: Boolean,
    private val gh: (List<String>) -> ByteArray,
) {
    private val assets = files.associateBy { it.name }
    private val repository = read("repo", "view", "--json", "url", "--jq", ".url").trim()
        .let { url ->
            require(url.startsWith("https://github.com/")) { "Expected a github.com repository" }
            url.removePrefix("https://github.com/")
        }
    private val hashes by lazy { assets.mapValues { digest(it.value.readBytes()) } }
    private val api = "repos/$repository"

    init {
        require(repository.matches(Regex("[a-zA-Z0-9_.-]+/[a-zA-Z0-9_.-]+")))
        require(tag.matches(Regex("[a-zA-Z0-9][a-zA-Z0-9._-]*")))
        require(settings.expectedSha.matches(Regex("[a-f0-9]{40}")))
        require(assets.isNotEmpty() && assets.size == files.size) { "Expected distinct GitHub assets" }
        require(files.all { it.isFile && it.length() > 0 && it.name.matches(Regex("[a-zA-Z0-9._-]+")) }) { "Invalid GitHub asset" }
    }

    fun upload() {
        val release = identify(start = !settings.resume)
        val missing = missingAssets(release)
        check(release.isDraft || missing.isEmpty()) { "Incomplete published release $tag" }
        missing.forEach { name ->
            val url = "https://uploads.github.com/$api/releases/${release.databaseId}/assets?name=$name"
            read("api", url, "-H", "Content-Type: application/octet-stream", "--input", assets.getValue(name).absolutePath, "-X", "POST")
        }
    }

    fun publish(): Long? {
        val release = verifyComplete()
        if (release.isDraft) {
            val failure = try {
                val body = notes?.let { listOf("-f", "body=$it") }.orEmpty()
                request(listOf("api", "$api/releases/${release.databaseId}", "-X", "PATCH", "-F", "draft=false") + body)
                null
            } catch (failure: GradleException) {
                failure
            }
            val published = verifyComplete()
            check(published.databaseId == release.databaseId) { "GitHub release identity changed for $tag" }
            if (published.isDraft) throw GradleException("GitHub release $tag remains a draft", failure)
            if (failure == null) return release.databaseId
        }
        return null
    }

    private fun verifyComplete(): Release {
        val release = identify(start = false)
        check(missingAssets(release).isEmpty()) { "Missing GitHub assets for $tag" }
        return release
    }

    private fun identify(start: Boolean): Release {
        val release = json.decodeFromString<Release>(read("release", "view", tag, "--repo", "github.com/$repository", "--json", "databaseId,tagName,isDraft,body"))
        check(release.databaseId > 0 && release.tagName == tag) { "Unexpected GitHub release for $tag" }
        val ref = reference("ref/tags/$tag")
        val target = if (ref.type == "tag") reference("tags/${ref.sha}") else ref
        check(target == GitObject("commit", settings.expectedSha)) { "Remote tag mismatch for $tag" }
        val attempt = Attempt(repository, release.databaseId, tag, target.sha, hashes, notes?.let { digest(it.encodeToByteArray()) })
        val path = settings.attempt.toPath()
        if (start && Files.notExists(path)) {
            Files.writeString(path, json.encodeToString(attempt), StandardOpenOption.CREATE_NEW)
        }
        check(json.decodeFromString<Attempt>(Files.readString(path)) == attempt) { "GitHub release attempt changed for $tag" }
        if (!release.isDraft && notes != null) {
            check(release.body?.lines() == notes.lines()) { "Different GitHub release notes for $tag" }
        }
        return release
    }

    private fun reference(path: String) = json.decodeFromString<Reference>(read("api", "$api/git/$path")).`object`

    private fun missingAssets(release: Release): Set<String> {
        val pages = read("api", "$api/releases/${release.databaseId}/assets", "--paginate", "--slurp")
        val remote = json.decodeFromString<List<List<Asset>>>(pages)
        check(remote.isNotEmpty()) { "Missing GitHub asset inventory" }
        val inventory = remote.flatten()
        check(inventory.distinctBy { it.name }.size == inventory.size) { "Duplicate GitHub asset" }
        inventory.forEach { asset ->
            val file = assets[asset.name] ?: error("Unexpected GitHub asset ${asset.name}")
            check(asset.state == "uploaded" && asset.size == file.length()) { "Incomplete GitHub asset ${asset.name}" }
            val bytes = request(listOf("api", "$api/releases/assets/${asset.id}", "-H", "Accept: application/octet-stream"))
            val expected = hashes.getValue(asset.name)
            check(digest(bytes) == expected) { "Different GitHub asset ${asset.name}" }
            if (requireDigests) {
                check(asset.digest != null) { "Missing GitHub digest for ${asset.name}" }
                check(asset.digest == "sha256:$expected") { "Different GitHub digest for ${asset.name}" }
            }
        }
        return assets.keys - inventory.map { it.name }.toSet()
    }

    private fun read(vararg arguments: String) = request(arguments.toList()).decodeToString()

    private fun request(arguments: List<String>) = gh(
        if (arguments.first() == "api") arguments + listOf("--hostname", "github.com") else arguments,
    )

    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
}
