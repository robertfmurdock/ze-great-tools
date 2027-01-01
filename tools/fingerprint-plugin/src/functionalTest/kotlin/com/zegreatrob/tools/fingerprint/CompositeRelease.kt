package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

internal open class CompositeRelease(val store: File, private val plugins: List<File>) {
    data class Candidate(val previous: String, val version: String, val match: Boolean)
    data class Stop(val output: String, val proof: Boolean) {
        fun assertStop(reason: String) {
            output.contains(reason).assertIsEqualTo(true, output)
            proof.assertIsEqualTo(false)
        }
    }

    val origin = store.resolve("origin.git")
    val keys = store.resolve("keys")
    val ring = keys.resolve("trusted.gpg")
    val central = LocalCentral(store.resolve("public"))
    val portal = LocalPortal(central.publicRoot) {
        "sample/action/1.0.1/action-1.0.1.jar.asc" in central.reads &&
            "sample/processor/1.0.1/processor-1.0.1.jar.asc" in central.reads
    }
    var checkout = store.resolve("producer").apply { mkdirs() }
    val environment = store.resolve("env")
    val pair = listOf("aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log")

    fun git(vararg args: String): String {
        val process = ProcessBuilder("git", "-c", "user.name=Test", "-c", "user.email=test@example.org", *args).directory(checkout).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { output }
        return output.trim()
    }

    fun clone(name: String) {
        checkout = store.resolve(name).apply { mkdirs() }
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
            .withEnvironment(cleanCompositeEnvironment + env + publisher + exports)
            .withArguments(
                *args, "-PstrictSelectiveInputs=true", "-Pstore=$store", "-PselectiveDeliveryKeyring=$ring",
                "-PselectiveCentralProfile=sample", "-PselectiveCentralJournal=$store/journal",
                "-PselectiveCentralTestPort=${central.port}", "-PselectivePortalTestPort=${portal.port}",
                "--no-watch-fs", "--no-configuration-cache", "--no-build-cache", "-q",
            )
        return if (failure) runner.buildAndFail() else runner.build()
    }

    fun exports() = environment.readLines().filter { it.isNotEmpty() }.associate { it.substringBefore('=') to it.substringAfter('=') }

    fun bootstrap(signingKey: (File, String, File) -> Unit, vararg publications: String) {
        keys.mkdir()
        Files.setPosixFilePermissions(keys.toPath(), PosixFilePermissions.fromString("rwx------"))
        signingKey(keys, "release", ring)
        check(compositeTemplate.resolve("gh").copyTo(store.resolve("gh")).setExecutable(true))
        git("init", "--bare", origin.path)
        git("init", "-b", "main")
        git("config", "user.name", "Test")
        git("config", "user.email", "test@example.org")
        git("remote", "add", "origin", origin.path)
        git("add", ".")
        git("commit", "-m", "uniform")
        git("tag", "-a", "1.0.0", "-m", "baseline")
        git("push", "-u", "origin", "main", "--tags")
        run(*publications, "aggregateFingerprints", "-Pversion=1.0.0")
        run("captureUniformRelease", "--uniform-version=1.0.0", "-Pversion=1.0.0")
    }

    fun edit(name: String, change: String) {
        checkout.source(name).writeText(change)
        git("commit", "-am", "[patch] $change")
        git("push", "origin", "main")
    }

    fun stage(candidate: Candidate): Candidate {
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
