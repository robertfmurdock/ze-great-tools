package com.zegreatrob.tools.checks

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import org.gradle.api.logging.Logging
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.UUID

internal interface CheckRequests {
    fun create(): Long
    fun update(id: Long, summary: String, conclusion: String?)
}

internal class ChecksClient private constructor(
    private val token: String,
    private val url: String,
    private val sha: String,
) : CheckRequests {
    private val client by lazy { HttpClient.newHttpClient() }

    override fun create(): Long {
        val body = buildJsonObject {
            put("name", "Gradle")
            put("external_id", UUID.randomUUID().toString())
            put("head_sha", sha)
            put("status", "in_progress")
        }
        return Json.parseToJsonElement(send("POST", url, body)).jsonObject.getValue("id").jsonPrimitive.long
    }

    override fun update(id: Long, summary: String, conclusion: String?) {
        send(
            "PATCH",
            "$url/$id",
            buildJsonObject {
                put("status", if (conclusion == null) "in_progress" else "completed")
                if (conclusion != null) put("conclusion", conclusion)
                put(
                    "output",
                    buildJsonObject {
                        put("title", "Gradle ${conclusion ?: "in progress"}")
                        put("summary", summary)
                    },
                )
            },
        )
    }

    private fun send(method: String, target: String, body: JsonObject): String {
        val request = HttpRequest.newBuilder(URI.create(target))
            .timeout(Duration.ofSeconds(2))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("Content-Type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString(body.toString())).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) throw CheckRejected(response.statusCode())
        return response.body()
    }

    companion object {
        fun fromEnvironment(environment: Map<String, String> = System.getenv()): ChecksClient? {
            val token = environment["GRADLE_CHECKS_TOKEN"]?.takeIf { it.isNotBlank() } ?: return null
            val api = (environment["GRADLE_CHECKS_API"] ?: "https://api.github.com").trimEnd('/')
            val repo = environment.target("REPOSITORY")
            val sha = environment.target("SHA")
            if (!validApi(api) || repo == null || !repo.matches(Regex("[a-zA-Z0-9_-]+/[a-zA-Z0-9_.-]+")) ||
                sha == null || !sha.matches(Regex("[0-9a-fA-F]{40}"))
            ) {
                Logging.getLogger(ChecksClient::class.java).warn("GitHub Checks disabled. Check GRADLE_CHECKS_REPOSITORY, GRADLE_CHECKS_SHA and GRADLE_CHECKS_API.")
                return null
            }
            return ChecksClient(token, "$api/repos/$repo/check-runs", sha)
        }

        private fun Map<String, String>.target(key: String) = this["GRADLE_CHECKS_$key"]
            ?: this["GITHUB_$key"]?.takeIf { this["GITHUB_ACTIONS"] == "true" }

        private fun validApi(api: String): Boolean {
            val uri = runCatching { URI.create(api) }.getOrNull() ?: return false
            return uri.host != null && uri.userInfo == null && uri.query == null && uri.fragment == null &&
                (uri.scheme == "https" || (uri.scheme == "http" && uri.host == "127.0.0.1"))
        }
    }
}

internal class CheckRejected(val status: Int) : Exception()
