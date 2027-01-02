package com.zegreatrob.tools.npm

import com.sun.net.httpserver.HttpServer
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test

class NpmRegistryTest {
    @TempDir lateinit var dir: File

    @Test
    fun versionOnlyChangeRetainsLatestUntilAMalformedCandidateInvalidatesTheReport() = setup(object {
        val published = Registry(archive("1.2.3"))
        val report = dir.resolve("build/npm/comparison.json")
        val build = GradleRunner.create().withProjectDir(dir).withPluginClasspath()
            .withArguments("comparePublishedNpmPackage", "--configuration-cache")
        init {
            dir.resolve("candidate.tgz").pack(Entry("package.json", """{"name":"@tools/cli","version":"1.3.0"}"""))
            dir.resolve("settings.gradle").writeText("rootProject.name = 'consumer'")
            dir.resolve("build.gradle").writeText(
                """
                plugins { id 'com.zegreatrob.tools.npm-package' }
                version = '1.3.0'
                compareNpmPackages.candidate.set(file('candidate.tgz'))
                comparePublishedNpmPackage {
                    packageName.set('@tools/cli')
                    registry.set('${published.registry}')
                }
                """.trimIndent(),
            )
        }
    }) exercise {
        build.build()
        val retained = report.readText()
        dir.resolve("candidate.tgz").pack(Entry("README", "missing package.json"))
        retained to build.buildAndFail()
    } verifyAnd { (retained, failed) ->
        failed.output.contains("Missing package/package.json").assertIsEqualTo(true)
        report.exists().assertIsEqualTo(false)
        retained.assertIsEqualTo("""{"packageName":"@tools/cli","baseline":"1.2.3","selected":"1.2.3","changes":[]}""")
        published.requests.toList().assertIsEqualTo(listOf("GET /@tools%2Fcli/latest", "GET /@tools%2Fcli/1.2.3", "GET /cli.tgz"))
    } teardown {
        published.close()
    }

    @Test
    fun changedReadmeCannotSelectAnOlderReleaseThanLatest() = setup(object {
        val published = Registry(archive("1.2.3"))
        val candidate = archive("1.1.9", Entry("README.md", "edited"))
    }) exercise {
        runCatching { NpmRegistry(published.registry).compare("@tools/cli", "1.1.9", candidate, emptySet()) }
    } verifyAnd { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Cannot select @tools/cli@1.1.9 after 1.2.3")
    } teardown {
        published.close()
    }

    @Test
    fun executableChangeSelectsTheSharedVersionWhileHonoringMetadataExclusions() = setup(object {
        val published = Registry(archive("1.2.3", Entry("cli", "run")))
        val candidate = dir.resolve("current.tgz").apply {
            pack(
                Entry("package.json", """{"name":"@tools/cli","version":"1.10.0","devDependencies":{"typescript":"5"}}"""),
                Entry("cli", "run", executable = true),
            )
        }.readBytes()
    }) exercise {
        NpmRegistry(published.registry).compare("@tools/cli", "1.10.0", candidate, setOf("devDependencies"))
    } verifyAnd { result ->
        result.assertIsEqualTo(NpmComparison("@tools/cli", "1.2.3", "1.10.0", listOf("cli")))
        published.requests.toList().assertIsEqualTo(listOf("GET /@tools%2Fcli/latest", "GET /@tools%2Fcli/1.2.3", "GET /cli.tgz"))
    } teardown {
        published.close()
    }

    @Test
    fun substitutedTarballCannotAuthorizeRetentionEvenIfContentsMatch() = setup(object {
        val published = Registry(archive("1.2.3", Entry("cli", "run")), served = archive("1.2.3"))
        val candidate = archive("1.3.0")
    }) exercise {
        runCatching { NpmRegistry(published.registry).compare("@tools/cli", "1.3.0", candidate, emptySet()) }
    } verifyAnd { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Conflicting npm package @tools/cli@1.2.3")
    } teardown {
        published.close()
    }

    private fun archive(version: String, vararg entries: Entry) = dir.resolve("$version.tgz").apply {
        pack(Entry("package.json", """{"name":"@tools/cli","version":"$version"}"""), *entries)
    }.readBytes()

    private class Registry(baseline: ByteArray, served: ByteArray = baseline) {
        val requests = CopyOnWriteArrayList<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val registry = "http://127.0.0.1:${server.address.port}"
        val digest = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-512").digest(baseline))

        init {
            server.createContext("/") { exchange ->
                requests.add("${exchange.requestMethod} ${exchange.requestURI.rawPath}")
                val bytes = when (exchange.requestURI.rawPath) {
                    "/@tools%2Fcli/latest" -> """{"name":"@tools/cli","version":"1.2.3"}""".toByteArray()
                    "/@tools%2Fcli/1.2.3" -> """{"name":"@tools/cli","version":"1.2.3","dist":{"integrity":"sha512-$digest","tarball":"$registry/cli.tgz"}}""".toByteArray()
                    else -> served
                }
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            server.start()
        }

        fun close() = server.stop(0)
    }
}
