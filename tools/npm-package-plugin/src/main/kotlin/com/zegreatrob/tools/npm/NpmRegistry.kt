package com.zegreatrob.tools.npm

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.util.Base64

internal data class NpmComparison(val packageName: String, val baseline: String, val selected: String, val changes: List<String>)

internal class NpmRegistry(registry: String) {
    private val origin = URI(registry)
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build()

    init {
        require(origin.host != null && origin.userInfo == null && origin.query == null && origin.fragment == null && origin.path in listOf("", "/"))
        require(origin.scheme == "https" || (origin.scheme == "http" && origin.host == "127.0.0.1"))
    }

    fun compare(name: String, version: String, candidate: ByteArray, excluded: Set<String>): NpmComparison {
        checkCoordinate(name, version)
        val ignored = excluded + "version"
        val current = candidate.checkedManifest(name, version, ignored)
        val baseline = latest(name)
        val previous = download(name, baseline).checkedManifest(name, baseline, ignored)
        val paths = changedPaths(previous, current)
        require(paths.isEmpty() || version.newerThan(baseline)) { "Cannot select $name@$version after $baseline" }
        return NpmComparison(name, baseline, if (paths.isEmpty()) baseline else version, paths)
    }

    private fun download(name: String, version: String): ByteArray {
        val dist = metadata(name, version).path("dist")
        val tarball = URI(dist.requiredText("tarball"))
        require(tarball.scheme == origin.scheme && tarball.rawAuthority == origin.rawAuthority) { "Unexpected tarball origin for $name@$version" }
        val bytes = checkNotNull(get(tarball)) { "Missing tarball for $name@$version" }
        require(bytes.integrity() == dist.requiredText("integrity")) { "Conflicting npm package $name@$version" }
        return bytes
    }

    fun latest(name: String): String {
        val version = metadata(name, "latest").requiredText("version")
        require(stable.matches(version)) { "Invalid latest version for $name" }
        return version
    }

    fun absent(name: String) = get(origin.resolve("/${name.replace("/", "%2F")}")) == null

    fun accepted(candidate: ApprovedNpmPackage): Boolean {
        val data = lookup(candidate.name, candidate.version) ?: return false
        require(data.path("dist").requiredText("integrity") == candidate.bytes.integrity()) { "Conflicting npm package $candidate" }
        return true
    }

    private fun metadata(name: String, selector: String) = checkNotNull(lookup(name, selector)) { "Missing npm $name@$selector" }

    private fun lookup(name: String, selector: String): JsonNode? {
        val bytes = get(origin.resolve("/${name.replace("/", "%2F")}/$selector")) ?: return null
        val data = json.readTree(bytes)
        require(data.requiredText("name") == name && (selector == "latest" || data.requiredText("version") == selector)) {
            "Unexpected npm metadata for $name@$selector"
        }
        return data
    }

    private fun get(uri: URI): ByteArray? {
        val request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(60)).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
        if (response.statusCode() == 404) return null
        check(response.statusCode() == 200) { "Cannot verify $uri (HTTP ${response.statusCode()})" }
        return response.body()
    }
}

private val json = ObjectMapper()
    .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
private val packageName = Regex("(@[a-z0-9][a-z0-9._-]*/)?[a-z0-9][a-z0-9._-]*")
private val stable = Regex("(0|[1-9][0-9]*)[.](0|[1-9][0-9]*)[.](0|[1-9][0-9]*)")

private fun JsonNode.requiredText(key: String) = requireNotNull(path(key).textValue()) { "Missing npm $key" }

internal fun ByteArray.checkedManifest(name: String, version: String, ignored: Set<String>): Map<String, PackageFile> {
    val contents = inputStream().packageContents(ignored, "$name@$version")
    require(contents.name == name && contents.version == version) { "Expected npm archive for $name@$version" }
    return contents.files
}

internal fun ByteArray.integrity() = "sha512-" + Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-512").digest(this))

internal fun String.newerThan(previous: String) = split('.').zip(previous.split('.'))
    .firstOrNull { (a, b) -> a != b }
    ?.let { (a, b) -> a.toBigInteger() > b.toBigInteger() } == true

internal fun checkCoordinate(name: String, version: String) {
    require(packageName.matches(name) && stable.matches(version)) { "Expected a valid npm name and stable release version" }
}
