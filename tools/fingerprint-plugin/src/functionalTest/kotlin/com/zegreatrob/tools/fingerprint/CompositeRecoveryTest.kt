package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.BuildResult
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.io.File

@Tag("selective-rehearsal")
class CompositeRecoveryTest : FingerprintFunctionalTestBase() {
    @Test
    fun `each release resumes the fourth GitHub upload and the library successor retains both plugin versions after Action recovery`() = setup(Rehearsal()) {
        checkout.writeComposite(
            compositeRoot.replace("// Optional release plugin", """id("com.zegreatrob.tools.tagger")""") +
                """
                tagger {
                    releaseBranch = "main"
                    githubReleaseEnabled.set(true)
                    githubReleaseDraft.set(true)
                    githubReleaseAssets.from(saved, "build/selective/release.record", "build/selective/delivery.tsv")
                }
                """.trimIndent() + "\n",
        )
        bootstrap(::signingKey, ":libraries:processor:publish", ":libraries:library:publish", ":libraries:umbrella:publish", ":plugins:action:publish", ":plugins:logs:publish")
    } exercise {
        val uniform = publishAssets("1.0.0", uniform = true)
        clone("processor")
        edit("processor", "new processor")
        val processor = stage(calculate())
        val pause = stoppedDelivery("release", processor, decision = "paused")
        val pausedWrites = central.transitions + central.uploads + portal.requests
        central.loseReply = 2 to "start"
        val interrupted = stoppedDelivery("release", processor)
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
        val first = store.consume(processor.version)
        val action = publishAssets(processor.version)
        clone("successor")
        edit("library", "new library")
        val library = stage(calculate())
        delivery("release", library)
        val second = store.consume(library.version)
        val successor = publishAssets(library.version)
        clone("unchanged")
        git("commit", "--allow-empty", "-m", "[patch] unchanged production inputs")
        git("push", "origin", "main")
        val next = calculate()
        run("assemble", "check", "-Pversion=${next.version}")
        object {
            val promotions = listOf(uniform, action, successor)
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
        result.promotions.map { it.version }.assertIsEqualTo(listOf("1.0.0", "1.0.1", "1.0.2"))
        result.promotions.forEach { promotion ->
            promotion.interruption.contains("Interrupted fourth upload").assertIsEqualTo(true, promotion.interruption)
            promotion.publishedDuringInterruption.assertIsEqualTo(false)
            promotion.retryTasks.assertIsEqualTo(listOf(":validateGithubReleaseAssets", ":githubReleaseUpload", ":githubReleasePublish"))
            promotion.registryWrites.assertIsEqualTo(false)
            val log = store.resolve("drafts/${promotion.version}")
            val assets = pair + listOf("release.record", "delivery.tsv")
            log.resolve("transfers").readLines().assertIsEqualTo(assets + "delivery.tsv")
            log.resolve("published-notes").readLines().assertIsEqualTo(listOf("Downloads for ${promotion.version}"))
            val reads = log.resolve("reads").readLines()
            reads.filter { it.startsWith("drafts/") }.takeLast(4).sorted()
                .assertIsEqualTo(assets.map { "drafts/${promotion.version}/uploaded/$it" }.sorted())
            reads.filter { it.startsWith("releases/") }.sorted()
                .assertIsEqualTo(assets.map { "releases/${promotion.version}/$it" }.sorted())
        }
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

    private data class Promotion(
        val version: String,
        val interruption: String,
        val publishedDuringInterruption: Boolean,
        val retryTasks: List<String>,
        val registryWrites: Boolean,
    )

    private inner class Rehearsal : CompositeRelease(testProjectDir, System.getProperty("rehearsal.plugins").split(File.pathSeparator).map(::File)) {
        fun advances(version: String) = store.resolve("releases/$version/delivery.tsv").readLines()
            .filter { it.startsWith("central\t") && "/$version/" in it }
            .map { it.split('\t')[1] }

        fun github(version: String, saved: File, sha: String, resume: Boolean): BuildResult {
            checkout = projectDir("assets-$version-" + if (resume) "retry" else "initial")
            checkout.resolve("settings.gradle.kts").writeText("")
            saved.copyRecursively(checkout.resolve("assets"))
            checkout.resolve("build.gradle.kts").writeText(
                """
                plugins { id("com.zegreatrob.tools.tagger") }
                tagger {
                    githubReleaseEnabled.set(true)
                    githubReleaseDraft.set(true)
                    requireGithubAssetDigests.set(true)
                    verifiedGithubReleaseNotes.set("Downloads for $version")
                    githubReleaseAssets.from("assets/aggregate-fingerprint.txt", "assets/aggregate-fingerprint-manifest.log", "assets/release.record", "assets/delivery.tsv")
                    verifyGithubRelease(
                        expectedSha = providers.environmentVariable("APPROVED_COMMIT").get(),
                        attempt = file(property("store")!!).resolve("drafts/${'$'}version/attempt.json"),
                        resume = providers.environmentVariable("RESUME_DRAFT").get().toBooleanStrict()
                    )
                }
                """.trimIndent(),
            )
            val env = mapOf("APPROVED_COMMIT" to sha, "RESUME_DRAFT" to resume.toString(), "GH_REPO" to "sample/project")
            return if (resume) {
                run("githubReleasePublish", "-Pversion=$version", exports = env)
            } else {
                run("githubReleasePublish", "-Pversion=$version", "-x", "tag", exports = env, failure = true)
            }
        }

        fun publishAssets(version: String, uniform: Boolean = false): Promotion {
            val assets = saveAssets(version, uniform)
            val sha = git("rev-parse", "HEAD")
            fun writes() = listOf(central.transitions.size, central.uploads.size, portal.requests.size)
            val before = writes()
            val interruption = github(version, assets, sha, resume = false)
            val premature = store.resolve("releases/$version").exists()
            val retry = github(version, assets, sha, resume = true)
            return Promotion(version, interruption.output, premature, retry.tasks.map { it.path }, writes() != before)
        }

        private fun saveAssets(version: String, uniform: Boolean): File {
            val assets = store.resolve("drafts/$version/assets")
            val build = checkout.resolve("build")
            val records = if (uniform) build else build.resolve("selective")
            val aggregate = if (uniform) build else build.resolve("candidate")
            pair.forEach { aggregate.resolve(it).copyTo(assets.resolve(it)) }
            records.resolve(if (uniform) "uniform.record" else "release.record").copyTo(assets.resolve("release.record"))
            records.resolve("delivery.tsv").copyTo(assets.resolve("delivery.tsv"))
            return assets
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
    }
}
