package com.zegreatrob.tools

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Base64

internal class CentralService(port: Int?) {
    private val local = port?.let { "http://127.0.0.1:$it" }
    private val staging = (local ?: "https://ossrh-staging-api.central.sonatype.com") + "/service/local/staging"
    private val publicRoot = (local ?: "https://repo.maven.apache.org") + "/maven2"
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build()
    private val authorization by lazy {
        val credentials = if (local != null) {
            "test:test"
        } else {
            listOf("SONATYPE_USERNAME", "SONATYPE_PASSWORD").joinToString(":") {
                requireNotNull(System.getenv(it)?.takeIf(String::isNotBlank)) { "Missing $it" }
            }
        }
        "Basic " + Base64.getEncoder().encodeToString(credentials.toByteArray())
    }

    fun download(path: String) = send(HttpRequest.newBuilder(URI("$publicRoot/$path")).GET())

    fun requireCredentials() {
        check(authorization.isNotBlank())
    }

    fun start(profile: String, description: String): String {
        val response = post("profiles/$profile/start", mapOf("description" to description))
        return (response.json()["data"] as Map<*, *>)["stagedRepositoryId"] as String
    }

    fun discover(profile: String, description: String): String {
        val repositories = send(request("profile_repositories/$profile").GET()).json()["data"] as List<*>
        val match = repositories.map { it as Map<*, *> }.filter { it["description"] == description }
        return requireNotNull(match.singleOrNull()?.get("repositoryId") as? String) {
            "Need one repository for $profile and $description, found ${match.size}"
        }
    }

    fun matches(id: String, path: String, bytes: ByteArray) = send(request("deployByRepositoryId/$id/$path").GET()).contentEquals(bytes)

    fun upload(id: String, path: String, bytes: ByteArray) {
        send(request("deployByRepositoryId/$id/$path").PUT(HttpRequest.BodyPublishers.ofByteArray(bytes)))
    }

    fun transition(action: String, id: String, description: String) {
        post("bulk/$action", mapOf("description" to description, "stagedRepositoryIds" to listOf(id), "autoDropAfterRelease" to false))
    }

    fun state(id: String): String {
        val result = send(request("repository/$id").GET()).json()
        check(result["repositoryId"] == id && result["transitioning"] == false) { "Inspect Central repository $id before resuming: $result" }
        return result["type"] as String
    }

    private fun post(path: String, data: Map<String, Any>) = send(
        request(path).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(JsonOutput.toJson(mapOf("data" to data)))),
    )

    private fun request(path: String) = HttpRequest.newBuilder(URI("$staging/$path"))
        .header("Authorization", authorization).header("Accept", "application/json")

    private fun send(builder: HttpRequest.Builder): ByteArray {
        val request = builder.timeout(Duration.ofMinutes(2)).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
        check(response.statusCode() in 200..299) { "Central ${request.method()} ${request.uri()} returned ${response.statusCode()}. Inspect before resuming." }
        return response.body()
    }

    private fun ByteArray.json() = JsonSlurper().parse(this) as Map<*, *>
}
