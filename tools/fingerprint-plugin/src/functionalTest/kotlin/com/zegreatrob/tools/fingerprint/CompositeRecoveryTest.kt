package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

@Tag("selective-rehearsal")
class CompositeRecoveryTest : FingerprintFunctionalTestBase() {
    @Test
    fun `processor release resumes Action on a new runner and the library successor retains both plugin versions`() = setup(Rehearsal()) {
        bootstrap()
    } exercise {
        edit("processor", "new processor")
        val processor = stage()
        val pause = stoppedDelivery("release", processor, decision = "paused")
        val pausedWrites = central.transitions + central.uploads + portal.requests
        central.interruptSecond = true
        val interrupted = stoppedDelivery("release", processor)
        central.interruptSecond = false
        clone("central-retry")
        delivery("restoreSelectiveAttempt", processor)
        git("push", "origin", ":refs/tags/${processor.version}")
        val missing = stoppedDelivery("resumeSelectivePortal", processor)
        git("push", "origin", "refs/tags/${processor.version}")
        central.ambiguous = true
        val ambiguous = stoppedDelivery("resumeSelectivePortal", processor)
        central.ambiguous = false
        val rejected = stoppedDelivery("resumeSelectivePortal", processor)
        val initial = central.uploads.toList()
        clone("portal-retry")
        delivery("restoreSelectiveAttempt", processor)
        val intent = store.resolve("journal/${processor.version}/portal-0/intent")
        intent.copyTo(intent.resolveSibling("rejected-unpublished"))
        portal.reject = false
        portal.delayed = true
        val delayed = stoppedDelivery("resumeSelectivePortal", processor)
        portal.delayed = false
        portal.unsignedMarker = true
        val incompatible = stoppedDelivery("resumeSelectivePortal", processor)
        portal.unsignedMarker = false
        delivery("resumeSelectivePortal", processor)
        val afterRetry = central.uploads.toList()
        val first = consume(processor.version)
        publishAssets(processor.version)
        clone("successor")
        edit("library", "new library")
        val library = stage()
        delivery("release", library)
        val second = consume(library.version)
        publishAssets(library.version)
        clone("unchanged")
        git("commit", "--allow-empty", "-m", "[patch] unchanged production inputs")
        git("push", "origin", "main")
        val next = calculate()
        run("assemble", "check", "-Pversion=${next.version}")
        object {
            val paused = pause
            val writesDuringPause = pausedWrites
            val interruption = interrupted
            val missingTag = missing
            val uncertain = ambiguous
            val rejection = rejected
            val pending = delayed
            val marker = incompatible
            val uploadsBeforeRetry = initial
            val uploadsAfterRetry = afterRetry
            val consumers = listOf(first, second)
            val snapshot = next
        }
    } verifyAnd { result ->
        result.paused.assertStop("requires current approval")
        result.writesDuringPause.assertIsEqualTo(emptyList())
        result.interruption.assertStop("before resumeSelectivePortal")
        result.missingTag.assertStop("Missing remote tag 1.0.1")
        result.uncertain.assertStop("found 2")
        result.rejection.assertStop("Portal rejected")
        result.pending.assertStop("Delivery mismatch at @portal")
        result.marker.assertStop("Marker metadata differs")
        result.marker.assertStop("Missing signature")
        central.transitions.assertIsEqualTo(List(3) { listOf("start", "close", "promote") }.flatten())
        portal.centralVerifiedAtFirstRequest.assertIsEqualTo(true)
        result.uploadsAfterRetry.assertIsEqualTo(result.uploadsBeforeRetry)
        portal.requests.assertIsEqualTo(listOf("publish sample.action:1.0.1", "publish sample.action:1.0.1", "activate sample.action:1.0.1"))
        val first = advances("1.0.1")
        val second = advances("1.0.2")
        first.map { it.substringBefore("/1.0.1/") }.toSet()
            .assertIsEqualTo(setOf("sample/processor", "sample/umbrella", "sample/action", "sample/action/sample.action.gradle.plugin"))
        second.map { it.substringBefore("/1.0.2/") }.toSet()
            .assertIsEqualTo(setOf("sample/library", "sample/umbrella"))
        central.uploads.sorted()
            .assertIsEqualTo((first + second).flatMap { listOf(it, "$it.asc", "$it.md5", "$it.sha1") }.sorted())
        result.consumers.assertIsEqualTo(
            listOf(
                listOf("new processor", "original library", "logging enabled"),
                listOf("new processor", "new library", "logging enabled"),
            ),
        )
        result.snapshot.previous.assertIsEqualTo("1.0.2")
        result.snapshot.match.assertIsEqualTo(true)
        result.snapshot.version.assertIsEqualTo("1.0.3-SNAPSHOT")
    } teardown {
        central.stop()
        portal.stop()
    }

    private data class Candidate(val previous: String, val version: String, val match: Boolean)
    private data class Stop(val output: String, val proof: Boolean) {
        fun assertStop(reason: String) {
            output.contains(reason).assertIsEqualTo(true, output)
            proof.assertIsEqualTo(false)
        }
    }

    private inner class Rehearsal {
        val store = testProjectDir
        val origin = store.resolve("origin.git")
        val keys = store.resolve("keys")
        val ring = keys.resolve("trusted.gpg")
        val central = LocalCentral(store.resolve("public"))
        val portal = LocalPortal(central.publicRoot) {
            "sample/action/1.0.1/action-1.0.1.jar.asc" in central.reads &&
                "sample/processor/1.0.1/processor-1.0.1.jar.asc" in central.reads
        }
        var checkout = projectDir("producer")
        val environment = store.resolve("env")
        val cleanEnvironment = System.getenv().filterKeys { name ->
            listOf("GH_", "GITHUB_", "GRADLE_PUBLISH_", "SONATYPE_", "FINGERPRINT_", "VERIFIED_AGGREGATE").none { name.startsWith(it) }
        }
        val pair = listOf("aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log")
        val plugins = System.getProperty("rehearsal.plugins").split(File.pathSeparator).map(::File)

        fun git(vararg args: String) {
            val process = ProcessBuilder("git", "-c", "user.name=Test", "-c", "user.email=test@example.org", *args).directory(checkout).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            check(process.waitFor() == 0) { output }
        }

        fun clone(name: String) {
            checkout = projectDir(name)
            git("clone", "-b", "main", origin.path, ".")
            git("config", "user.name", "Test")
            git("config", "user.email", "test@example.org")
        }

        fun run(vararg args: String, exports: Map<String, String> = emptyMap(), failure: Boolean = false): BuildResult {
            environment.writeText("")
            val publisher = if (args.first() in setOf("release", "resumeSelectivePortal")) {
                mapOf(
                    "GRADLE_PUBLISH_KEY" to "test",
                    "GRADLE_PUBLISH_SECRET" to "test",
                    "GRADLE_PORTAL_URL" to "http://127.0.0.1:${portal.port}",
                )
            } else {
                emptyMap()
            }
            val env = mapOf(
                "GITHUB_ENV" to environment.path,
                "PATH" to "$store:${System.getenv("PATH")}",
            )
            val runner = GradleRunner.create().withProjectDir(checkout).withPluginClasspath(plugins)
                .withEnvironment(cleanEnvironment + env + publisher + exports)
                .withArguments(
                    *args, "-Pstore=$store", "-PselectiveDeliveryKeyring=$ring",
                    "-PselectiveCentralProfile=sample", "-PselectiveCentralJournal=$store/journal",
                    "-PselectiveCentralTestPort=${central.port}", "-PselectivePortalTestPort=${portal.port}",
                    "--no-watch-fs", "--no-configuration-cache", "--no-build-cache", "-q",
                )
            return if (failure) runner.buildAndFail() else runner.build()
        }

        fun exports() = environment.readLines().filter { it.isNotEmpty() }.associate { it.substringBefore('=') to it.substringAfter('=') }

        val template = File(requireNotNull(javaClass.getResource("/composite")).toURI())

        fun consume(version: String): List<String> {
            fun consumer(name: String, task: String): List<String> {
                val dir = projectDir("consumer-$version-$name")
                dir.resolve("settings.gradle").writeText("""pluginManagement { repositories { maven { url = new File(settingsDir.parentFile, 'portal') } } }""")
                if (name == "action") {
                    template.resolve("consumer.gradle").copyTo(dir.resolve("build.gradle"))
                    template.resolve("ReadOutputs.java").copyTo(dir.resolve("src/main/java/ReadOutputs.java"))
                } else {
                    dir.resolve("build.gradle").writeText("""plugins { id 'sample.logs' version '1.0.0' }""")
                }
                return GradleRunner.create().withProjectDir(dir).withTestKitDir(dir.resolve("home")).withEnvironment(cleanEnvironment)
                    .withArguments(task, "-Pumbrella=$version", "--offline", "--no-build-cache", "--no-watch-fs", "-q")
                    .build().output.trim().lines()
            }
            return consumer("action", "readOutputs") + consumer("logs", "logExample")
        }

        fun bootstrap() {
            keys.mkdir()
            Files.setPosixFilePermissions(keys.toPath(), PosixFilePermissions.fromString("rwx------"))
            signingKey(keys, "release", ring)
            store.resolve("gh").apply {
                writeText(
                    """
                    #!/bin/sh
                    case "$2" in
                      view) test -d "$store/releases/$3" && echo false ;;
                      download) cp "$store/releases/$3/$5" "$7" ;;
                      *) exit 1 ;;
                    esac
                    """.trimIndent(),
                )
                check(setExecutable(true))
            }
            writeComposite()
            git("init", "--bare", origin.path)
            git("init", "-b", "main")
            git("remote", "add", "origin", origin.path)
            git("add", ".")
            git("commit", "-m", "uniform")
            git("tag", "-a", "1.0.0", "-m", "baseline")
            git("push", "-u", "origin", "main", "--tags")
            run(":libraries:processor:publish", ":libraries:library:publish", ":libraries:umbrella:publish", ":plugins:action:publish", ":plugins:logs:publish", "aggregateFingerprints", "-Pversion=1.0.0")
            run("captureUniformRelease", "--uniform-version=1.0.0", "-Pversion=1.0.0")
            publishAssets("1.0.0", uniform = true)
            clone("processor")
        }

        private fun writeComposite() {
            fun copy(from: String, to: String = from) = template.resolve(from).copyTo(checkout.resolve(to))
            for (build in listOf("", "libraries/", "plugins/")) {
                copy(build + "settings.gradle.kts")
                copy(if (build.isEmpty()) "build.gradle.kts" else "publishing.gradle.kts", build + "build.gradle.kts")
            }
            for (name in listOf("library", "processor")) {
                copy("library.gradle.kts", "libraries/$name/build.gradle.kts")
                source(name).apply { parentFile.mkdirs() }.writeText("original $name")
            }
            copy("GenerateMessage.java", "libraries/processor/src/main/java/sample/GenerateMessage.java")
            checkout.resolve("libraries/processor/src/main/resources/META-INF/services/javax.annotation.processing.Processor")
                .apply { parentFile.mkdirs() }.writeText("sample.GenerateMessage")
            copy("umbrella.gradle.kts", "libraries/umbrella/build.gradle.kts")
            for (name in listOf("action", "logs")) {
                copy("plugin.gradle.kts", "plugins/$name/build.gradle.kts")
                copy("Example.java", "plugins/$name/src/main/java/sample/Example.java")
                checkout.resolve("plugins/$name/src/main/resources/request.txt").apply { parentFile.mkdirs() }
                    .writeText(if (name == "action") "${'$'}processor" else "logs")
            }
            checkout.resolve(".gitignore").writeText("build/\n.gradle/\n.kotlin/\n")
        }

        fun advances(version: String) = store.resolve("releases/$version/delivery.tsv").readLines()
            .filter { it.startsWith("central\t") && "/$version/" in it }
            .map { it.split('\t')[1] }

        fun publishAssets(version: String, uniform: Boolean = false) {
            val assets = store.resolve("drafts/$version")
            val build = checkout.resolve("build")
            val records = if (uniform) build else build.resolve("selective")
            val aggregate = if (uniform) build else build.resolve("candidate")
            pair.forEach { aggregate.resolve(it).copyTo(assets.resolve(it)) }
            records.resolve(if (uniform) "uniform.record" else "release.record").copyTo(assets.resolve("release.record"))
            records.resolve("delivery.tsv").copyTo(assets.resolve("delivery.tsv"))
            val published = store.resolve("releases/$version")
            published.parentFile.mkdirs()
            Files.move(assets.toPath(), published.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
        }

        fun source(name: String) = checkout.resolve("libraries/$name/src/main/resources/$name.txt")
        fun edit(name: String, change: String) {
            source(name).writeText(change)
            git("commit", "-am", "[patch] $change")
            git("push", "origin", "main")
        }

        fun calculate(): Candidate {
            val previous = run("previousVersion").output.trim().lines().last()
            run("compareRelease", "--github", "--export-match", "-Pversion=$previous")
            val match = exports()["FINGERPRINT_MATCHES_PREVIOUS"] == "true"
            val calculation = run("calculateVersion", "-PexportToGithub=true", "-PtaggerForceSnapshot=$match")
            val version = exports().getValue("TAGGER_VERSION")
            check(match || "SNAPSHOT" !in version) { calculation.output }
            return Candidate(previous, version, match)
        }

        fun stage(): Candidate {
            val candidate = calculate()
            val previous = "-PpreviousTag=${candidate.previous}"
            run("assemble", "check", "exportSelectiveComparison", "-Pversion=${candidate.version}", previous)
            val exports = exports()
            val comparison = "-Pversion=" + exports.getValue("FINGERPRINT_COMPARISON_VERSION")
            run("planSelectivePublication", "--candidate=${candidate.version}", comparison, previous, exports = exports)
            run("stageSelectivePublication", comparison, previous, "-PselectiveDelivery=approved", exports = exports)
            return candidate
        }

        fun stoppedDelivery(task: String, candidate: Candidate, decision: String = "approved"): Stop {
            val failure = delivery(task, candidate, failure = true, decision = decision)
            return Stop(failure.output, checkout.resolve("build/selective/delivery.tsv").exists())
        }

        fun delivery(task: String, candidate: Candidate, failure: Boolean = false, decision: String = "approved") = run(
            task,
            "-PpreviousTag=${candidate.previous}",
            "-Pversion=${candidate.version}",
            "-PselectiveDelivery=$decision",
            failure = failure,
        )
    }
}
