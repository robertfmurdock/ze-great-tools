package com.zegreatrob.tools.npm

import com.sun.net.httpserver.HttpServer
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.GZIPInputStream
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
                Entry("cli", "run", "0755"),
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

    @Test
    fun recoveryCannotSubmitAgainWhenTheRegistryStillReportsAbsence() = setup(object {
        val published = Registry(archive("1.2.3"))
        val candidate = archive("1.3.0", Entry("README", "new"))
        val digest = candidate.sha256()
        fun approved() = ApprovedNpmPackage("@tools/cli", "1.3.0", dir.resolve("1.3.0.tgz"), digest)
        var submissions = 0
    }) exercise {
        val lost = runCatching {
            NpmRegistry(published.registry).deliverApproved(listOf(approved())) {
                submissions++
                throw java.io.IOException("Acknowledgement lost")
            }
        }
        lost to runCatching { NpmRegistry(published.registry).recover(listOf(approved())) }
    } verifyAnd { (lost, recovery) ->
        lost.exceptionOrNull()?.message.assertIsEqualTo("Acknowledgement lost")
        recovery.exceptionOrNull()?.message.assertIsEqualTo("Unconfirmed submission for @tools/cli@1.3.0")
        submissions.assertIsEqualTo(1)
        published.requests.count { it == "GET /@tools%2Fcli/1.3.0" }.assertIsEqualTo(2)
    } teardown {
        published.close()
    }

    @Test
    fun losingGroupAndOtherExecuteOnThePackedRuntimeSelectsAndDeliversOnlyTheApprovedArchive() = setup(object {
        init {
            npmPack(runtimePackage("1.2.3", "rwxr-xr-x"), runtimePackage("1.3.0", "rwxr--r--"))
        }
        val baseline = dir.resolve("tools-cli-1.2.3.tgz")
        val candidate = dir.resolve("tools-cli-1.3.0.tgz")
        val bytes = candidate.readBytes()
        val approved = ApprovedNpmPackage("@tools/cli", "1.3.0", candidate, bytes.sha256())
        val published = Registry(baseline.readBytes())
        val registry = NpmRegistry(published.registry)
        val submissions = mutableListOf<List<String>>()
    }) exercise {
        val comparison = registry.compare("@tools/cli", "1.3.0", bytes, emptySet())
        val reads = published.requests.toList()
        published.requests.clear()
        val delivered = registry.deliver(approved, NpmOperation.CHANGES, emptySet()) {
            submissions.add(published.requests.toList())
            published.accepted = it
        }
        Triple(comparison, reads, delivered)
    } verifyAnd { (comparison, reads, delivered) ->
        baseline.packedModes().assertIsEqualTo(mapOf("package/runtime.js" to "755", "package/cli.js" to "755"))
        candidate.packedModes().assertIsEqualTo(mapOf("package/runtime.js" to "744", "package/cli.js" to "755"))
        comparison.assertIsEqualTo(NpmComparison("@tools/cli", "1.2.3", "1.3.0", listOf("runtime.js")))
        val lookup = listOf("GET /@tools%2Fcli/latest", "GET /@tools%2Fcli/1.2.3", "GET /cli.tgz")
        reads.assertIsEqualTo(lookup)
        delivered.assertIsEqualTo("1.3.0")
        val target = "GET /@tools%2Fcli/1.3.0"
        val preflight = listOf(target) + lookup
        submissions.assertIsEqualTo(listOf(preflight))
        published.requests.toList().assertIsEqualTo(preflight + target)
        published.accepted?.contentEquals(bytes).assertIsEqualTo(true)
    } teardown {
        published.close()
    }

    @Test
    fun unchangedApprovedPackageRetainsTheActualNpmVersion() = setup(object {
        val runtime = Entry("runtime.js", "run", "0744")
        val published = Registry(archive("1.2.3", runtime))
        val candidate = archive("1.3.0", runtime)
        val digest = candidate.sha256()
        val approved = ApprovedNpmPackage("@tools/cli", "1.3.0", dir.resolve("1.3.0.tgz"), digest)
        var submissions = 0
    }) exercise {
        NpmRegistry(published.registry).deliver(approved, NpmOperation.CHANGES, emptySet()) { submissions++ }
    } verifyAnd { actual ->
        actual.assertIsEqualTo("1.2.3")
        submissions.assertIsEqualTo(0)
        published.requests.count { it.endsWith("/latest") }.assertIsEqualTo(1)
    } teardown {
        published.close()
    }

    @Test
    fun aPackageCannotRedirectAnApprovedUploadUsingPublishConfig() = setup(object {
        val file = dir.resolve("candidate.tgz").apply {
            pack(Entry("package.json", """{"name":"@tools/cli","version":"1.3.0","publishConfig":{"registry":"https://elsewhere.invalid"}}"""))
        }
        val digest = file.readBytes().sha256()
    }) exercise {
        runCatching { ApprovedNpmPackage("@tools/cli", "1.3.0", file, digest) }
    } verify { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Cannot publish @tools/cli@1.3.0 with private or publishConfig settings")
    }

    @Test
    fun onlyClearanceForTheMissingTargetCanResumeAnUncertainDelivery() = setup(object {
        val published = Registry(archive("1.2.3"))
        val candidate = archive("1.3.0", Entry("README", "new"))
        val digest = candidate.sha256()
        val approved = ApprovedNpmPackage("@tools/cli", "1.3.0", dir.resolve("1.3.0.tgz"), digest)
        val submissions = mutableListOf<String>()
        fun retry(clearance: String) = NpmRegistry(published.registry).recover(listOf(approved), setOf(clearance)) {
            submissions.add(clearance)
            published.accepted = it
        }
    }) exercise {
        val stale = runCatching { retry("@tools/cli@1.2.3") }
        stale to retry("@tools/cli@1.3.0")
    } verifyAnd { (stale, actual) ->
        stale.exceptionOrNull()?.message.assertIsEqualTo("Unknown npm retry clearance")
        actual.assertIsEqualTo(mapOf("@tools/cli" to "1.3.0"))
        submissions.assertIsEqualTo(listOf("@tools/cli@1.3.0"))
        published.accepted?.contentEquals(candidate).assertIsEqualTo(true)
    } teardown {
        published.close()
    }

    @Test
    fun deliveryRejectsARepackedCandidateBeforeLookingUpTheTarget() = setup(object {
        val published = Registry(archive("1.2.3"))
        val candidate = archive("1.3.0")
        val digest = candidate.sha256()
        val build = GradleRunner.create().withProjectDir(dir).withPluginClasspath()
            .withArguments("deliverNpmPackage", "--approved-sha256=$digest", "--configuration-cache")
        init {
            archive("1.3.0", Entry("README", "changed after approval"))
            dir.resolve("settings.gradle").writeText("rootProject.name = 'consumer'")
            dir.resolve("build.gradle").writeText(
                """
                plugins { id 'com.zegreatrob.tools.npm-package' }
                version = '1.3.0'
                compareNpmPackages.candidate.set(file('1.3.0.tgz'))
                comparePublishedNpmPackage {
                    packageName.set('@tools/cli')
                    registry.set('${published.registry}')
                }
                """.trimIndent(),
            )
        }
    }) exercise {
        build.buildAndFail()
    } verifyAnd { result ->
        result.output.contains("Changed npm package @tools/cli@1.3.0").assertIsEqualTo(true)
        published.requests.toList().assertIsEqualTo(emptyList())
    } teardown {
        published.close()
    }

    @Test
    fun retryFindsTheApprovedDiggerBytesAfterLostAcknowledgementEvenWhenLatestMoved() = setup(object {
        val selected = dir.resolve("digger-cli-js.tgz").apply {
            pack(
                Entry("package.json", """{"name":"@continuous-excellence/digger","version":"1.3.0","package-name":"@continuous-excellence/digger","bin":{"digger":"kotlin/bin/digger"},"main":"kotlin/command-line-tools-digger-cli.js"}"""),
                Entry("kotlin/bin/digger", "#!/usr/bin/env node", "0755"),
                Entry("kotlin/command-line-tools-digger-cli.js", "console.log('digger')"),
            )
        }
        val published = Registry(archive("1.2.3"), name = "@continuous-excellence/digger")
        var submissions = 0
        val digest = selected.readBytes().sha256()
        fun approved() = listOf(ApprovedNpmPackage("@continuous-excellence/digger", "1.3.0", selected, digest))
    }) exercise {
        val lost = runCatching {
            NpmRegistry(published.registry).deliverApproved(approved()) {
                submissions++
                published.accepted = it
                throw java.io.IOException("Acknowledgement lost")
            }
        }
        published.latest = "1.4.0"
        lost to NpmRegistry(published.registry).recover(approved())
    } verifyAnd { (lost, result) ->
        lost.exceptionOrNull()?.message.assertIsEqualTo("Acknowledgement lost")
        result.assertIsEqualTo(mapOf("@continuous-excellence/digger" to "1.3.0"))
        submissions.assertIsEqualTo(1)
        published.accepted?.contentEquals(selected.readBytes()).assertIsEqualTo(true)
        published.requests.toList().assertIsEqualTo(
            listOf("GET /@continuous-excellence%2Fdigger/1.3.0", "GET /@continuous-excellence%2Fdigger/latest", "GET /@continuous-excellence%2Fdigger/1.3.0"),
        )
    } teardown {
        published.close()
    }

    @Test
    fun conflictingOrUncertainSecondTargetStopsTheEntireBatch() = setup(object {
        val published = Registry(archive("1.2.3"))
        val candidate = archive("1.3.0")
        val second = dir.resolve("other.tgz").apply {
            pack(Entry("package.json", """{"name":"@tools/other","version":"1.3.0"}"""))
        }
        val cli = ApprovedNpmPackage("@tools/cli", "1.3.0", dir.resolve("1.3.0.tgz"), candidate.sha256())
        val other = ApprovedNpmPackage("@tools/other", "1.3.0", second, second.readBytes().sha256())
        var submissions = 0
    }) exercise {
        fun attempt(vararg packages: ApprovedNpmPackage) = runCatching {
            NpmRegistry(published.registry).deliverApproved(packages.toList()) { submissions++ }
        }.exceptionOrNull()?.message
        val duplicate = attempt(cli, cli)
        val conflict = attempt(cli, other)
        published.otherStatus = 503
        Triple(duplicate, conflict, attempt(cli, other))
    } verifyAnd { (duplicate, conflict, uncertain) ->
        duplicate.assertIsEqualTo("Duplicate npm targets")
        conflict.assertIsEqualTo("Conflicting npm package @tools/other@1.3.0")
        uncertain.assertIsEqualTo("Cannot verify ${published.registry}/@tools%2Fother/1.3.0 (HTTP 503)")
        submissions.assertIsEqualTo(0)
    } teardown {
        published.close()
    }

    @Test
    fun testmintsJsNeedsExplicitFirstPublicationEvenWithPublicAccessInItsManifest() = setup(object {
        val name = "@continuous-excellence/testmints-js"
        val published = Registry(archive("1.2.3"), name = name).apply { missing = true }
        val tar = dir.resolve("testmints-js.tgz").apply {
            pack(Entry("package.json", """{"name":"@continuous-excellence/testmints-js","version":"1.3.0","publishConfig":{"access":"public"},"peerDependencies":{"@playwright/test":"^1.64.1"}}"""))
        }
        val submissions = mutableListOf<NpmOperation>()
    }) exercise {
        val pkg = ApprovedNpmPackage(name, "1.3.0", tar, tar.readBytes().sha256())
        fun attempt(intent: NpmOperation) = NpmRegistry(published.registry).deliver(pkg, intent, emptySet()) {
            submissions.add(intent)
            published.accepted = it
        }
        val regular = runCatching { attempt(NpmOperation.CHANGES) }
        published.missing = false
        val existing = runCatching { attempt(NpmOperation.FIRST) }
        published.missing = true
        Triple(regular, existing, attempt(NpmOperation.FIRST))
    } verifyAnd { (regular, existing, delivered) ->
        regular.exceptionOrNull()?.message.assertIsEqualTo("Missing npm $name@latest")
        existing.exceptionOrNull()?.message.assertIsEqualTo("Package already exists: $name")
        delivered.assertIsEqualTo("1.3.0")
        submissions.assertIsEqualTo(listOf(NpmOperation.FIRST))
        published.requests.count { it == "GET /@continuous-excellence%2Ftestmints-js" }.assertIsEqualTo(2)
    } teardown {
        published.close()
    }

    @Test
    fun publicSubmissionUsesTheExactBytesWithoutScriptsOrAmbientRegistrySettings() = setup(object {
        val bytes = archive("1.3.0", Entry("README", "verified"))
        val stub = dir.resolve("capture").apply {
            writeText(
                """
                #!/bin/sh
                set -eu
                output=$(dirname "$0")
                cp "$2" "${'$'}output/submitted.tgz"
                printf '%s\n' "$@" > "${'$'}output/arguments"
                """.trimIndent(),
            )
            setExecutable(true)
        }
    }) exercise {
        publishUsing(stub.absolutePath, bytes)
    } verify {
        dir.resolve("submitted.tgz").readBytes().contentEquals(bytes).assertIsEqualTo(true)
        val args = dir.resolve("arguments").readLines()
        args.first().assertIsEqualTo("publish")
        args.drop(2).take(6).assertIsEqualTo(
            listOf("--access=public", "--provenance", "--ignore-scripts", "--tag=latest", "--fetch-retries=0", "--registry=https://registry.npmjs.org"),
        )
        args.takeLast(2).map { it.substringBefore('=') }.assertIsEqualTo(listOf("--userconfig", "--globalconfig"))
        File(args[1]).exists().assertIsEqualTo(false)
    }

    private fun runtimePackage(version: String, runtimePermissions: String): File {
        val source = dir.resolve(version).apply { mkdir() }
        source.resolve("package.json").writeText("""{"name":"@tools/cli","version":"$version","bin":{"cli":"cli.js"}}""")
        source.resolve("cli.js").writeText("#!/usr/bin/env node")
        val runtime = source.resolve("runtime.js").apply { writeText("run") }
        Files.setPosixFilePermissions(runtime.toPath(), PosixFilePermissions.fromString(runtimePermissions))
        return source
    }

    private fun npmPack(baseline: File, candidate: File) {
        val pack = ProcessBuilder("npm", "pack", "--offline", "--ignore-scripts", baseline.path, candidate.path)
            .directory(dir).redirectErrorStream(true).start()
        val output = pack.inputStream.bufferedReader().readText()
        check(pack.waitFor() == 0) { output }
    }

    private fun File.packedModes() = TarArchiveInputStream(GZIPInputStream(inputStream())).use { tar ->
        generateSequence { tar.nextEntry }.filter { it.name.endsWith(".js") }.associate { it.name to it.mode.toString(8) }
    }

    private fun ByteArray.sha256() = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(this))

    private fun archive(version: String, vararg entries: Entry) = dir.resolve("$version.tgz").apply {
        pack(Entry("package.json", """{"name":"@tools/cli","version":"$version"}"""), *entries)
    }.readBytes()

    private class Registry(baseline: ByteArray, served: ByteArray = baseline, name: String = "@tools/cli") {
        val path = "/" + name.replace("/", "%2F")
        val requests = CopyOnWriteArrayList<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val registry = "http://127.0.0.1:${server.address.port}"

        @Volatile var accepted: ByteArray? = null

        @Volatile var missing = false

        @Volatile var otherStatus = 200

        @Volatile var latest = "1.2.3"
        val digest = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-512").digest(baseline))

        init {
            server.createContext("/") { exchange ->
                requests.add("${exchange.requestMethod} ${exchange.requestURI.rawPath}")
                val acceptedBytes = accepted
                val bytes = when (exchange.requestURI.rawPath) {
                    path -> if (missing) null else served

                    "$path/latest" -> if (missing) null else """{"name":"$name","version":"$latest"}""".toByteArray()

                    "$path/1.3.0" -> acceptedBytes?.let {
                        val sri = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-512").digest(it))
                        """{"name":"$name","version":"1.3.0","dist":{"integrity":"sha512-$sri"}}""".toByteArray()
                    }

                    "$path/1.2.3" -> """{"name":"$name","version":"1.2.3","dist":{"integrity":"sha512-$digest","tarball":"$registry/cli.tgz"}}""".toByteArray()

                    "/@tools%2Fother/1.3.0" -> """{"name":"@tools/other","version":"1.3.0","dist":{"integrity":"sha512-wrong"}}""".toByteArray()

                    else -> served
                }
                if (bytes == null) {
                    exchange.sendResponseHeaders(404, -1)
                    exchange.close()
                } else {
                    exchange.sendResponseHeaders(if (exchange.requestURI.path.startsWith("/@tools/other/")) otherStatus else 200, bytes.size.toLong())
                    exchange.responseBody.use { it.write(bytes) }
                }
            }
            server.start()
        }

        fun close() = server.stop(0)
    }
}
