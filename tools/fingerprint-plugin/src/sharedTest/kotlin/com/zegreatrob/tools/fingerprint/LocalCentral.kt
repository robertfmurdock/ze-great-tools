package com.zegreatrob.tools.fingerprint

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress

internal class LocalCentral(val publicRoot: File) {
    val reads = mutableListOf<String>()
    val uploads = mutableListOf<String>()
    val transitions = mutableListOf<String>()
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { exchange -> exchange.use { it.handleRequest() } }
        start()
    }
    val port = server.address.port
    fun stop() = server.stop(0)

    @Volatile var ambiguous = false

    @Volatile var failedValidation = false

    @Volatile var delayed = false

    @Volatile var loseReply: Pair<Int, String>? = null
    private var number = 0
    private var description = ""
    private var state = "open"
    private fun HttpExchange.handleRequest() {
        val path = requestURI.path
        val body = requestBody.readBytes()
        val id = "sample-$number"
        val staging = publicRoot.resolveSibling("sonatype").resolve(id)
        if (!path.startsWith("/maven2/")) check(requestHeaders.getFirst("Authorization") == "Basic dGVzdDp0ZXN0")
        if (delayed && path.startsWith("/maven2/sample/other/1/")) {
            sendResponseHeaders(404, -1)
            return
        }
        val reported = if (failedValidation) "failed" else state
        val result = when {
            path.endsWith("/profile_repositories/sample") -> {
                val ids = if (ambiguous) listOf(id, "another") else listOf(id)
                ids.joinToString(",", """{"data":[""", "]}") { """{"repositoryId":"$it","type":"$state","description":"$description","transitioning":false}""" }.toByteArray()
            }

            requestMethod == "GET" && path.contains("/deployByRepositoryId/") ->
                staging.resolve(path.substringAfter("/$id/")).readBytes()

            path.startsWith("/maven2/") -> {
                check(requestHeaders["Authorization"] == null)
                reads.add(path.removePrefix("/maven2/"))
                publicRoot.resolve(path.removePrefix("/maven2/")).readBytes()
            }

            requestMethod == "PUT" -> {
                val name = path.removePrefix("/service/local/staging/deployByRepositoryId/$id/")
                uploads.add(name)
                staging.resolve(name).apply { parentFile.mkdirs() }.writeBytes(body)
                byteArrayOf()
            }

            path.endsWith("/profiles/sample/start") -> {
                number++
                description = body.decodeToString().substringAfter("\"description\":\"").substringBefore('"')
                state = "open"
                transitions.add("start")
                """{"data":{"stagedRepositoryId":"sample-$number"}}""".toByteArray()
            }

            path.endsWith("/repository/sample-1") && number == 2 -> """{"repositoryId":"sample-1","type":"released","transitioning":false}""".toByteArray()

            path.endsWith("/repository/$id") -> """{"repositoryId":"sample-$number","type":"$reported","transitioning":false}""".toByteArray()

            path.contains("/bulk/") -> {
                val action = path.substringAfterLast('/')
                check(body.decodeToString().contains("\"stagedRepositoryIds\":[\"$id\"]"))
                if (action == "promote") staging.copyRecursively(publicRoot)
                transitions.add(action)
                state = if (action == "close") "closed" else "released"
                byteArrayOf()
            }

            else -> error(path)
        }
        val operation = when {
            requestMethod == "POST" -> path.substringAfterLast('/')
            requestMethod == "PUT" && path.endsWith(".asc") -> "signature"
            else -> null
        }
        if (operation != null && loseReply == (number to operation)) {
            loseReply = null
            return
        }
        sendResponseHeaders(200, result.size.toLong())
        responseBody.write(result)
    }
}
