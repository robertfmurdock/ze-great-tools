package com.zegreatrob.tools.fingerprint

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress

internal class LocalPortal(private val artifacts: File, private val centralVerified: () -> Boolean) {
    var centralVerifiedAtFirstRequest: Boolean? = null
    private var activated = false
    val downloads = mutableListOf<String>()
    val requests = mutableListOf<String>()

    @Volatile var delayed = false

    @Volatile var unsignedMarker = false

    @Volatile var reject = true
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { exchange ->
            exchange.use {
                if (it.requestMethod == "GET") {
                    check(it.requestHeaders["Authorization"] == null)
                    val path = it.requestURI.path.removePrefix("/m2/")
                    val file = artifacts.resolve(path)
                    val marker = unsignedMarker && ".gradle.plugin/" in path
                    if (activated && !delayed && file.isFile && !(marker && path.endsWith(".asc"))) {
                        downloads.add(path)
                        val bytes = if (marker) file.readText().replace("<name>Producer</name>", "").toByteArray() else file.readBytes()
                        it.sendResponseHeaders(200, bytes.size.toLong())
                        it.responseBody.write(bytes)
                    } else {
                        it.sendResponseHeaders(404, -1)
                    }
                } else {
                    check(it.requestHeaders.getFirst("Authorization").contains("test"))
                    val body = it.requestBody.readBytes().decodeToString()
                    val id = Regex("sample[.](action|logs)").find(body)!!.value
                    val operation = if ("pluginVersion" in body) "publish" else "activate"
                    val version = Regex(""""(?:pluginVersion|version)"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1)
                    if (requests.isEmpty()) centralVerifiedAtFirstRequest = centralVerified()
                    if (!reject && operation == "activate") activated = true
                    requests.add("$operation $id:$version")
                    val response = if (reject) {
                        """{"failed":true,"errorMessage":"Portal rejected"}"""
                    } else {
                        """{"failed":false,"warning":false,"pluginId":"$id","version":"$version","publishTo":{}}"""
                    }.toByteArray()
                    it.sendResponseHeaders(if (reject) 400 else 200, response.size.toLong())
                    it.responseBody.write(response)
                }
            }
        }
        start()
    }
    val port = server.address.port
    fun stop() = server.stop(0)
}
