package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class RootSelectivePublicationFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `a caller task blocks release until the declared producer input matches the staged candidate`() = setup(GitHubProject()) {
        prepareCoordinated()
        buildFile.appendText("\ntasks.register(\"ship\") { dependsOn(\"release\") }")
        fileUnderProject("plugins/plugin/build.gradle.kts").appendText("\nextra[\"selectivePublicationInputs\"] = files(\"spec.txt\")")
        writeProjectFile("plugins/plugin/spec.txt", "approved")
        coordinated("planSelectivePublication", "--candidate=2.0.0").build()
        coordinated("stageSelectivePublication").build()
    } exercise {
        fun ship() = runner().withArguments("ship", "-Pversion=2.0.0", "--no-configuration-cache", "--no-watch-fs")
        val spec = fileUnderProject("plugins/plugin/spec.txt")
        spec.writeText("changed")
        val blocked = ship().buildAndFail()
        spec.writeText("approved")
        blocked to ship().build()
    } verify { (blocked, shipped) ->
        blocked.assertStaleInput("spec.txt")
        blocked.task(":tag").assertIsEqualTo(null)
        blocked.task(":release").assertIsEqualTo(null)
        blocked.task(":githubRelease").assertIsEqualTo(null)
        shipped.output.lines().filter { it in setOf("tagging", "released", "published") }
            .assertIsEqualTo(listOf("tagging", "released", "published"))
    }

    @Test
    fun `a successful tag task cannot authorize release until GitHub resolves the tag to the approved revision`() = setup(GitHubProject()) {
        prepareCoordinated()
        coordinated("planSelectivePublication", "--candidate=2.0.0").build()
        coordinated("stageSelectivePublication").build()
    } exercise {
        fun release() = coordinated("release", "-Pversion=2.0.0")
        val approved = candidateTag.readText()
        candidateTag.writeText("""{"object":{"type":"commit","sha":"${"b".repeat(40)}"}}""")
        val conflict = release().buildAndFail()
        candidateTag.delete()
        val missing = release().buildAndFail()
        candidateTag.writeText(approved)
        Triple(conflict, missing, release().build())
    } verify { (conflict, missing, recovered) ->
        conflict.output.contains("GitHub tag 2.0.0 differs from the approved revision").assertIsEqualTo(true, conflict.output)
        missing.output.contains("Incomplete GitHub response").assertIsEqualTo(true, missing.output)
        listOf(conflict, missing).forEach { blocked ->
            blocked.task(":tag")?.outcome.assertIsEqualTo(TaskOutcome.FAILED)
            blocked.task(":release").assertIsEqualTo(null)
            blocked.output.lines().contains("published").assertIsEqualTo(false)
        }
        recovered.task(":release")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        recovered.output.lines().contains("published").assertIsEqualTo(true, recovered.output)
    }

    @Test
    fun `a coordinated plan cannot authorize tagging until every advancing producer has staged`() = setup(GitHubProject()) {
        prepareCoordinated()
        coordinated("planSelectivePublication", "--candidate=2.0.0").build()
    } exercise {
        val partial = coordinated("stageSelectivePublication", "-x", ":libraries:stageSelectivePublication").buildAndFail()
        val earlyApproval = assets.resolveSibling("build/selective/github-stage").exists()
        coordinated("stageSelectivePublication").build()
        val approved = coordinated("tag", "-Pversion=2.0.0").build()
        fun denied(vararg options: String) = coordinated("tag", "-Pversion=2.0.0", *options).buildAndFail().output
        val differentTag = denied("-PtagVersion=2.0.1", "-Pversion=2.0.0-SNAPSHOT")
        val differentCheckout = denied("-Pcheckout=plugins")
        val strictOptOut = denied("-PstrictSelectiveInputs=false")
        val portal = statuses.readText()
        statuses.writeText("""[[{"context":"distribution/1.0.0/Central","state":"success"}]]""")
        val noPortal = denied()
        statuses.writeText(portal)
        val signature = assets.resolve("repository/sample/other/2.0.0/other-2.0.0.pom.asc")
        val bytes = signature.readBytes()
        signature.delete()
        val unsigned = denied()
        signature.writeBytes(bytes)
        val source = fileUnderProject("libraries/other/build.gradle.kts")
        val original = source.readText()
        source.appendText("\ndependencies { constraints { api(\"sample:new:1\") } }")
        val stale = denied()
        source.writeText(original)
        newRevision()
        val changedRevision = denied()
        object {
            val partialOutput = partial.output
            val premature = earlyApproval
            val accepted = approved.output
            val denied = listOf(
                differentTag to "Tagger version 2.0.1 differs from project version 2.0.0-SNAPSHOT",
                differentCheckout to "Coordinated publication requires Tagger in the planned working directory",
                strictOptOut to "Use the same strictSelectiveInputs setting",
                noPortal to "Missing Portal delivery of sample.example:sample.example.gradle.plugin:1.0.0",
                unsigned to "Missing or unsafe file sample/other/2.0.0/other-2.0.0.pom.asc",
                stale to "Stale selective publication plan",
                changedRevision to "Stale selective publication plan",
            )
        }
    } verify { result ->
        result.partialOutput.contains("Coordinated planning and staging require all producer tasks").assertIsEqualTo(true, result.partialOutput)
        result.premature.assertIsEqualTo(false)
        result.accepted.contains("tagging").assertIsEqualTo(true, result.accepted)
        result.denied.forEach { (output, reason) ->
            output.contains(reason).assertIsEqualTo(true, output)
            output.lines().contains("tagging").assertIsEqualTo(false)
        }
        fileUnderProject("build/publications.zip").isFile.assertIsEqualTo(true)
        assets.resolve("repository/sample/other/2.0.0/other-2.0.0.pom").isFile.assertIsEqualTo(true)
        plan.readLines().drop(1).associate { it.substringBefore('\t') to it.split('\t')[1] }.assertIsEqualTo(
            mapOf("sample:bom" to "1.0.0", "sample:other" to "2.0.0", "sample:plugin" to "1.0.0", "sample.example:sample.example.gradle.plugin" to "1.0.0"),
        )
    }

    @Test
    fun `excluding tag cannot bypass coordinated approval when comparison properties are missing`() = setup(object {
        val released = fileUnderProject("released")
        val finalized = fileUnderProject("finalized")
    }) {
        writeProject(
            "composite",
            """
            import com.zegreatrob.tools.selectivePublication
            import com.zegreatrob.tools.archive.GitHubComparison
            plugins { id("com.zegreatrob.tools.fingerprint") }
            version = "4.0.0"
            fingerprintConfig { includedBuilds.set(setOf("plugins", "libraries")) }
            val github = providers.gradleProperty("previous").map { GitHubComparison("owner/repo", it, "a".repeat(40), file("previous")) }
            selectivePublication(setOf("plugins", "libraries"), github)
            tasks.register("tag")
            val cleanup = tasks.register("finish") {
                val file = file("finalized")
                doLast { file.writeText("finalized") }
            }
            tasks.register("release") {
                dependsOn("tag")
                finalizedBy(cleanup)
                val output = file("released")
                doLast { output.writeText("released") }
            }
        """,
        )
        runRoot("help")
    } exercise {
        runRoot("release", "-x", "tag", failure = true)
    } verify { result ->
        result.output.contains("Coordinated release requires a verified tag").assertIsEqualTo(true, result.output)
        released.exists().assertIsEqualTo(false)
        finalized.exists().assertIsEqualTo(false)
    }

    @Test
    fun `a fresh runner resumes the second build after a lost signature reply and withholds proof until Central is readable`() = setup(SignedRelease()) {
        prepareCentral("bom")
        service.loseReply = 2 to "signature"
    } exercise {
        runRoot("release", "-Pversion=2", "-PselectiveDelivery=paused", *trust, *centralOptions)
        val paused = service.transitions.toList() to service.uploads.toList()
        val interrupted = release(*centralOptions, failure = true)
        check(service.loseReply == null)
        val interruptedTransitions = service.transitions.toList()
        val interruptedProof = fileUnderProject("build/selective/delivery.tsv").exists()
        val resumed = projectDir("runner")
        listOf("plugins/plugin", "libraries/bom", "libraries/other").forEach { resumed.resolve(it).mkdirs() }
        listOf("settings.gradle.kts", "build.gradle.kts", "libraries/settings.gradle.kts", "plugins/settings.gradle.kts", "keys/trusted.gpg").forEach {
            fileUnderProject(it).copyTo(resumed.resolve(it))
        }
        fun resume(failure: Boolean) = GradleRunner.create().withProjectDir(resumed)
            .withPluginClasspath(System.getProperty("fingerprint.plugins").split(File.pathSeparator).map(::File))
            .withArguments("resumeSelectiveCentral", "-Pversion=2", "-PselectiveDelivery=approved", "-PselectiveDeliveryKeyring=${resumed.resolve("keys/trusted.gpg")}", *centralOptions, "--no-watch-fs")
            .let { if (failure) it.buildAndFail() else it.build() }
        val deliveryFile = resumed.resolve("build/selective/delivery.tsv")
        service.delayed = true
        val delayed = resume(true)
        val earlyProof = deliveryFile.exists()
        service.delayed = false
        resume(false)
        object {
            val pausedWrites = paused
            val interruption = interrupted.output
            val beforeResume = interruptedTransitions
            val prematureProof = interruptedProof
            val publicFailure = delayed.output
            val proofBeforeVerification = earlyProof
            val delivery = deliveryFile
        }
    } verifyAnd { result ->
        result.pausedWrites.assertIsEqualTo(emptyList<String>() to emptyList<String>())
        result.interruption.contains("Inspect Central :plugins").assertIsEqualTo(true, result.interruption)
        result.beforeResume.assertIsEqualTo(listOf("start", "close", "promote", "start"))
        result.prematureProof.assertIsEqualTo(false)
        result.publicFailure.contains("returned 404").assertIsEqualTo(true, result.publicFailure)
        result.proofBeforeVerification.assertIsEqualTo(false)
        service.transitions.assertIsEqualTo(listOf("start", "close", "promote", "start", "close", "promote"))
        val proof = result.delivery.readLines().drop(1).map { it.split('\t')[1] }
        val advances = listOf("sample/bom/2/bom-2.module", "sample/bom/2/bom-2.pom", "sample/plugin/2/plugin-2.jar", "sample/plugin/2/plugin-2.module", "sample/plugin/2/plugin-2.pom")
        proof.sorted().assertIsEqualTo((advances + listOf("sample/other/1/other-1.module", "sample/other/1/other-1.pom")).sorted())
        service.uploads.sorted().assertIsEqualTo(advances.flatMap { listOf(it, "$it.asc", "$it.md5", "$it.sha1") }.sorted())
    } teardown {
        service.stop()
    }

    @Test
    fun `central delivers only signed library advances and the next plan retains them`() = setup(SignedRelease()) {
        prepareCentral("other")
    } exercise {
        release(*centralOptions)
        val proof = fileUnderProject("build/selective/delivery.tsv")
        proof.resolveSibling("release.record").copyTo(fileUnderProject("assets/release.record"), overwrite = true)
        val saved = proof.copyTo(fileUnderProject("assets/delivery.tsv"), overwrite = true)
        runRoot("planSelectivePublication", "--candidate=3", *trust, *centralOptions)
        saved
    } verifyAnd { proof ->
        service.transitions.assertIsEqualTo(listOf("start", "close", "promote"))
        val expected = listOf("module", "pom").flatMap { role ->
            listOf("", ".asc", ".md5", ".sha1").map { "sample/other/2/other-2.$role$it" }
        }
        service.uploads.sorted().assertIsEqualTo(expected.sorted())
        expected.forEach { path ->
            fileUnderProject("public/$path").sha256().assertIsEqualTo(fileUnderProject("repo/$path").sha256())
        }
        proof.readLines().drop(1).map { it.split('\t')[1] }.sorted()
            .assertIsEqualTo(service.reads.filterNot { it.endsWith(".asc") }.sorted())
        fileUnderProject("build/selective/plan.tsv").readLines().drop(1).map { it.split('\t')[2] }
            .assertIsEqualTo(listOf("retain", "retain", "retain"))
    } teardown {
        service.stop()
    }

    @Test
    fun `local verification rejects a retained artifact replaced between planning and staging`() = setup(object {
        val assets = projectDir("assets")
    }) {
        changePlatformAfterPortableRelease("bom")
        deliveredUniformRelease(assets)
        optIn("""selectivePublication(file("assets/release.record"), file("repo"), mapOf("central" to file("repo")))""")
        runRoot("planSelectivePublication", "--candidate=4")
        fileUnderProject("repo/sample/other/1/other-1.pom").appendText("\n<!-- substituted -->")
    } exercise {
        runRoot("stageSelectivePublication", failure = true)
    } verify { result ->
        result.output.contains("Delivery mismatch at central for sample:other:1 (pom)").assertIsEqualTo(true, result.output)
        result.tasks.assertIsEqualTo(emptyList())
    }

    @Test
    fun `library only delivery publishes just the changed Maven owner and provides verified draft assets`() = setup(object {
        val draft = projectDir("draft")
    }) {
        deliveryProject("other")
    } exercise {
        releaseDelivery()
    } verify { result ->
        result.uploads()
            .assertIsEqualTo(listOf(":libraries:other:publishMainPublicationToInitialRepository"))
        draft.resolve("release.record").readBytes().contentEquals(fileUnderProject("build/selective/release.record").readBytes()).assertIsEqualTo(true)
        val pom = fileUnderProject("repo/sample/other/2/other-2.pom")
        fileUnderProject("central/sample/other/2/other-2.pom").readText().assertIsEqualTo(pom.readText())
        draft.resolve("delivery.tsv").readLines().filter { "/2/" in it }.map { it.substringBeforeLast('\t') }.sorted()
            .assertIsEqualTo(listOf("central\tsample/other/2/other-2.module", "central\tsample/other/2/other-2.pom"))
    }

    @Test
    fun `plugin delivery waits for approval and retries only the failed Portal request before replay`() = setup(object {
        val requests = fileUnderProject("requests")
        val failure = fileUnderProject("reject")
        val receipt = fileUnderProject("draft/delivery.tsv")
        val jar = testProjectDir.resolve("central/sample/plugin/2/plugin-2.jar")
        val marker = "sample/example/sample.example.gradle.plugin/2/sample.example.gradle.plugin-2.pom"
    }) {
        deliveryProject("bom")
    } exercise {
        val paused = releaseDelivery("paused")
        val premature = listOf(requests, receipt, jar).filter { it.exists() }
        failure.createNewFile()
        val rejected = releaseDelivery(failure = true)
        val incomplete = receipt.exists() || fileUnderProject("build/selective/delivery.tsv").exists()
        val delivered = jar.isFile && testProjectDir.resolve("central/$marker").isFile
        failure.delete()
        val original = jar.readBytes()
        jar.writeText("substituted")
        val conflict = releaseDelivery(failure = true)
        val preserved = jar.readText()
        jar.writeBytes(original)
        val retry = releaseDelivery()
        val replay = releaseDelivery()
        projectDir("draft").copyRecursively(projectDir("assets"), overwrite = true)
        runRoot("planSelectivePublication", "--candidate=3")
        object {
            val pausedUploads = paused.uploads()
            val earlyFiles = premature
            val failureOutput = rejected.output
            val claimedSuccess = incomplete
            val mavenSucceeded = delivered
            val conflictOutput = conflict.output
            val conflictingBytes = preserved
            val retryUploads = retry.uploads()
            val replayUploads = replay.uploads()
        }
    } verify { result ->
        result.pausedUploads.assertIsEqualTo(emptyList())
        result.earlyFiles.assertIsEqualTo(emptyList())
        result.failureOutput.contains("Portal rejected").assertIsEqualTo(true, result.failureOutput)
        result.claimedSuccess.assertIsEqualTo(false)
        result.mavenSucceeded.assertIsEqualTo(true)
        result.conflictOutput.contains("central for sample:plugin:2 (jar)").assertIsEqualTo(true, result.conflictOutput)
        result.conflictingBytes.assertIsEqualTo("substituted")
        result.retryUploads.assertIsEqualTo(listOf(":plugins:plugin:publishPlugins"))
        result.replayUploads.assertIsEqualTo(emptyList())
        fileUnderProject("build/selective/plan.tsv").readLines().drop(1).map { it.split('\t')[2] }.distinct()
            .assertIsEqualTo(listOf("retain"))
        requests.readLines().assertIsEqualTo(listOf("sample.example:2", "sample.example:2"))
        receipt.readLines().filter { it.startsWith("@portal\t") && "/2/" in it }.map { it.split('\t')[1] }.sorted()
            .assertIsEqualTo(listOf(marker, "sample/plugin/2/plugin-2.jar", "sample/plugin/2/plugin-2.module", "sample/plugin/2/plugin-2.pom"))
    }

    @Test
    fun `dry run preserves prior proof but skipped release blocks approved delivery even with publish as a finalizer`() = setup(object {
        val proof = fileUnderProject("build/selective/delivery.tsv")
    }) {
        deliveryProject("bom")
        proof.writeText("previous delivery")
        fileUnderProject("hold").createNewFile()
    } exercise {
        val preview = runRoot("release", "-Pversion=2", "-PselectiveDelivery=approved", "--dry-run")
        val inspected = proof.takeIf { it.exists() }?.readText()
        val held = runRoot("release", "-Pversion=2", "-PselectiveDelivery=approved", "-x", ":stageSelectivePublication")
        Triple(preview, inspected, held)
    } verify { (preview, inspected, result) ->
        preview.output.contains(":release SKIPPED").assertIsEqualTo(true, preview.output)
        inspected.assertIsEqualTo("previous delivery")
        result.task(":release")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.uploads().assertIsEqualTo(emptyList())
        proof.exists().assertIsEqualTo(false)
        fileUnderProject("draft/delivery.tsv").exists().assertIsEqualTo(false)
    }

    @Test
    fun `draft cannot reuse prior proof when release and publish are excluded`() = setup(object {}) {
        deliveryProject("other")
        fileUnderProject("build/selective/delivery.tsv").writeText("previous delivery")
    } exercise {
        runRoot("release", "githubReleaseUpload", "-Pversion=2", "-PselectiveDelivery=approved", "-x", ":release", "-x", ":publish")
    } verify { result ->
        result.task(":githubReleaseUpload")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        fileUnderProject("draft/delivery.tsv").exists().assertIsEqualTo(false)
    }

    @Test
    fun `excluding delivery preparation cannot bypass verification before staging or tagging`() = setup(object {}) {
        deliveryProject("other")
    } exercise {
        runRoot("release", "-Pversion=2", "-PselectiveDelivery=approved", "-x", ":prepareSelectiveDelivery", failure = true)
    } verify { result ->
        result.assertRefused("Selective delivery preparation did not complete")
        result.task(":tag").assertIsEqualTo(null)
        fileUnderProject("repo/sample/other/2/other-2.pom").exists().assertIsEqualTo(false)
        fileUnderProject("draft/delivery.tsv").exists().assertIsEqualTo(false)
    }

    @Test
    fun `selected Action waits for Central then retries a rejected publication without repeating Maven uploads`() = setup(SignedRelease()) {
        prepareActionRelease()
    } exercise {
        val rejected = portalBuild("release", failure = true)
        val uploads = service.uploads.toList()
        val premature = fileUnderProject("build/selective/delivery.tsv").exists()
        confirmNonpublication()
        portal.reject = false
        portalBuild("resumeSelectivePortal")
        Triple(rejected.output, uploads, premature)
    } verifyAnd { (rejection, initialUploads, premature) ->
        premature.assertIsEqualTo(false)
        initialUploads.contains("sample/action/2/action-2.jar").assertIsEqualTo(true)
        rejection.contains("Portal rejected").assertIsEqualTo(true, rejection)
        portal.centralVerifiedAtFirstRequest.assertIsEqualTo(true)
        portal.requests.assertIsEqualTo(listOf("publish sample.action:2", "publish sample.action:2", "activate sample.action:2"))
        service.uploads.assertIsEqualTo(initialUploads)
        val proof = fileUnderProject("build/selective/delivery.tsv").readText()
        val delivered = proof.lines().filter { it.startsWith("@portal\t") && "/2/" in it }.map { it.split('\t')[1] }
        delivered.contains("sample/action/2/action-2.jar").assertIsEqualTo(true)
        delivered.contains("sample/action/sample.action.gradle.plugin/2/sample.action.gradle.plugin-2.pom").assertIsEqualTo(true)
        portal.downloads.sorted().assertIsEqualTo(delivered.flatMap { listOf(it, "$it.asc") }.sorted())
    } teardown {
        service.stop()
        portal.stop()
    }

    @Test
    fun `the advised Portal resume after a lost Central reply requires the restored tag on origin`() = setup(PortalRecovery()) {
        portal.reject = false
        prepareUniformRelease()
        edit("processor", "new processor")
        stage(processor)
        central.loseReply = 2 to "start"
    } exercise {
        val interruption = stoppedDelivery("release", processor)
        val before = writes()
        val transitions = central.transitions.toList()
        clone("retry")
        delivery("restoreSelectiveAttempt", processor)
        git("push", "origin", ":refs/tags/1.0.1")
        val missing = stoppedDelivery("resumeSelectivePortal", processor)
        val after = writes()
        git("push", "origin", "refs/tags/1.0.1")
        delivery("resumeSelectivePortal", processor)
        object {
            val interrupted = interruption
            val initialTransitions = transitions
            val writesBeforeRestore = before
            val localOnly = missing
            val writesAfterRefusal = after
        }
    } verifyAnd { result ->
        result.interrupted.assertStop("before resumeSelectivePortal")
        result.initialTransitions.assertIsEqualTo(listOf("start", "close", "promote", "start"))
        result.localOnly.assertStop("Missing remote tag 1.0.1")
        result.writesAfterRefusal.assertIsEqualTo(result.writesBeforeRestore)
        central.transitions.assertIsEqualTo(List(2) { listOf("start", "close", "promote") }.flatten())
        portal.centralVerifiedAtFirstRequest.assertIsEqualTo(true)
        portal.requests.assertIsEqualTo(listOf("publish sample.action:1.0.1", "activate sample.action:1.0.1"))
        val proof = checkout.resolve("build/selective/delivery.tsv").readLines()
        fun advances(destination: String) = proof.filter { it.startsWith("$destination\t") && "/1.0.1/" in it }.map { it.split('\t')[1] }
        val maven = advances("central")
        val plugins = advances("@portal")
        val action = setOf("sample/action", "sample/action/sample.action.gradle.plugin")
        maven.map { it.substringBefore("/1.0.1/") }.toSet().assertIsEqualTo(action + "sample/processor")
        plugins.map { it.substringBefore("/1.0.1/") }.toSet().assertIsEqualTo(action)
        central.uploads.sorted().assertIsEqualTo(maven.distinct().flatMap { listOf(it, "$it.asc", "$it.md5", "$it.sha1") }.sorted())
        portal.downloads.sorted().assertIsEqualTo(plugins.distinct().flatMap { listOf(it, "$it.asc") }.sorted())
    } teardown {
        central.stop()
        portal.stop()
    }

    private inner class PortalRecovery : CompositeRelease(testProjectDir, System.getProperty("fingerprint.plugins").split(File.pathSeparator).map(::File)) {
        val processor = Candidate("1.0.0", "1.0.1", match = false)
        fun writes() = central.transitions + central.uploads + portal.requests

        fun prepareUniformRelease() {
            checkout.writeComposite(compositeRoot + """tasks.register("release")""")
            checkout.resolve("libraries/settings.gradle.kts").writeText("""include("processor")""")
            checkout.resolve("plugins/settings.gradle.kts").writeText("""include("action")""")
            bootstrap(::signingKey, ":libraries:processor:publish", ":plugins:action:publish")
            val published = store.resolve("releases/1.0.0")
            checkout.resolve("build/uniform.record").copyTo(published.resolve("release.record"))
            checkout.resolve("build/delivery.tsv").copyTo(published.resolve("delivery.tsv"))
        }
    }

    private inner class SignedRelease(verifyDelivery: Boolean = true) {
        lateinit var portal: LocalPortal
        val options get() = centralOptions + trust + "-PselectivePortalTestPort=${portal.port}"

        fun portalBuild(task: String, failure: Boolean = false) = GradleRunner.create().withProjectDir(testProjectDir)
            .withPluginClasspath(System.getProperty("fingerprint.plugins").split(File.pathSeparator).map(::File))
            .withEnvironment(System.getenv() + mapOf("GRADLE_PUBLISH_KEY" to "test", "GRADLE_PUBLISH_SECRET" to "test", "GRADLE_PORTAL_URL" to "http://127.0.0.1:${portal.port}"))
            .withArguments(task, "-Pversion=2", "-PselectiveDelivery=approved", *options, "--no-watch-fs")
            .let { if (failure) it.buildAndFail() else it.build() }

        fun confirmNonpublication() {
            val intent = fileUnderProject("journal/2/portal-0/intent")
            intent.copyTo(intent.resolveSibling("rejected-unpublished"))
        }

        fun prepareActionRelease() {
            prepareKeys()
            markerProjects()
            signPublications()
            configurePortalPublishers()
            publishUniformRelease(":plugins:action:publish", ":plugins:logs:publish")
            capturePortalRelease(this)
            localReleaseTasks()
            fileUnderProject("plugins/action/src/main/resources/change.txt").writeText("changed")
            service = LocalCentral(projectDir("public").also { projectDir("repo").copyRecursively(it) })
            portal = LocalPortal(projectDir("repo")) {
                fileUnderProject("central/sample/action/2/action-2.jar.asc").isFile &&
                    "sample/other/1/other-1.pom.asc" in service.reads
            }
            runRoot("planSelectivePublication", "--candidate=2", *options)
        }

        lateinit var service: LocalCentral
        val centralOptions get() = arrayOf("-PselectiveCentralProfile=sample", "-PselectiveCentralJournal=${testProjectDir.resolve("journal")}", "-PselectiveCentralTestPort=${service.port}")

        fun prepareCentral(change: String) {
            prepareKeys()
            uniformProjects()
            signPublications()
            publishUniformRelease(":plugins:plugin:publish")
            projectDir("repo").copyRecursively(projectDir("central"))
            projectDir("repo").copyRecursively(projectDir("public"))
            optIn("""selectivePublication(file("assets/release.record"), file("repo"), mapOf("central" to file("central")))""")
            localReleaseTasks()
            buildFile.appendText(
                """
                val initialize = tasks.register("initializeSonatypeStagingRepository") { doLast { error("unplanned initialization") } }
                val close = tasks.register("closeAndReleaseSonatypeStagingRepository") { doLast { error("unplanned close") } }
                val bulk = tasks.register("publish") { dependsOn(initialize); finalizedBy(close); doLast { error("bulk publish") } }
                val github = tasks.register("githubRelease") {
                    val proof = file("build/selective/delivery.tsv")
                    doLast { check(proof.isFile) }
                }
                tasks.named("release") { finalizedBy(bulk, github) }
                """,
            )
            runRoot("captureUniformRelease", "--uniform-version=1", *trust)
            fileUnderProject("build/uniform.record").copyTo(fileUnderProject("assets/release.record"))
            fileUnderProject("build/delivery.tsv").copyTo(fileUnderProject("assets/delivery.tsv"))
            changePlatform(change)
            service = LocalCentral(projectDir("public"))
            runRoot("planSelectivePublication", "--candidate=2", *trust, *centralOptions)
        }

        val keys = projectDir("keys")
        val ring = keys.resolve("trusted.gpg")
        val trust = if (verifyDelivery) arrayOf("-PselectiveDeliveryKeyring=$ring") else emptyArray()
        val staged = testProjectDir.resolve("repo/sample/bom/2")
        val generated = fileUnderProject("libraries/bom/build/publications/main/pom-default.xml")
        val interrupt = fileUnderProject("interrupt")
        fun release(vararg options: String, failure: Boolean = false) = runRoot(
            "release",
            "-Pversion=2",
            "-PselectiveDelivery=approved",
            *trust.ifEmpty { arrayOf("-PselectiveKeyring=$ring") },
            "--stacktrace",
            *options,
            failure = failure,
        )
        fun verifySignature(payload: File) = ProcessBuilder("gpgv", "--keyring", ring.path, "$payload.asc", payload.path).start().waitFor()

        fun snapshot() = staged.listFiles()!!.associate { it.name to (it.readBytes().toList() to it.lastModified()) }

        fun prepareKeys() {
            Files.setPosixFilePermissions(keys.toPath(), PosixFilePermissions.fromString("rwx------"))
            signingKey(keys, "release", ring)
        }

        fun prepare(changed: String? = "bom") {
            prepareKeys()
            deliveryProject(changed, signing = this)
        }
    }

    @Test
    fun `Portal marker capture reports missing signature and changed metadata and clears prior proof`() = setup(SignedRelease()) {
        prepareKeys()
        uniformPortalRelease(this)
        check(fileUnderProject("build/delivery.tsv").isFile)
        val marker = fileUnderProject("portal/sample/example/sample.example.gradle.plugin/1/sample.example.gradle.plugin-1.pom")
        check(File("$marker.asc").delete())
        marker.writeText(marker.readText().replace("<name>Producer</name>", ""))
    } exercise {
        runRoot("captureUniformRelease", "--uniform-version=1", *trust, failure = true)
    } verify { result ->
        val origin = "@portal for sample.example:sample.example.gradle.plugin:1 (pom)"
        result.assertRefused("Marker metadata differs at $origin (same declared target sample:plugin:1). Missing signature at $origin")
        fileUnderProject("build/delivery.tsv").exists().assertIsEqualTo(false)
    }

    @Test
    fun `signed delivery blocks the library upload until the retained jar is trusted and revokes replay proof without the staged marker signature`() = setup(SignedRelease()) {
        prepare(changed = "other")
        signingKey(keys, "other", keys.resolve("other.gpg"))
    } exercise {
        val jar = fileUnderProject("central/sample/plugin/1/plugin-1.jar")
        val signature = File("$jar.asc")
        val original = signature.readBytes()
        val sign = ProcessBuilder("gpg", "--homedir", keys.path, "--batch", "--yes", "--local-user", "other", "--armor", "--detach-sign", jar.path).start()
        check(sign.waitFor() == 0)
        check(ProcessBuilder("gpgv", "--keyring", keys.resolve("other.gpg").path, signature.path, jar.path).start().waitFor() == 0)
        val draft = fileUnderProject("draft/delivery.tsv")
        val proof = fileUnderProject("build/selective/delivery.tsv")
        val pending = testProjectDir.resolve("central/sample/other/2/other-2.pom")
        fun writes() = listOf(draft, proof, pending).filter { it.exists() }

        val refused = release(failure = true)
        val afterRelease = writes()
        val planning = runRoot("planSelectivePublication", "--candidate=2", *trust, failure = true)
        val afterPlanning = writes()

        signature.writeBytes(original)
        runRoot("planSelectivePublication", "--candidate=2", *trust)
        val delivered = release()
        val replay = release()
        val header = proof.readLines().first()
        val draftBeforeRetry = draft.readLines()
        val recordHash = fileUnderProject("draft/release.record").sha256()
        val deliveredPom = pending.isFile
        val marker = fileUnderProject("repo/sample/example/sample.example.gradle.plugin/1/sample.example.gradle.plugin-1.pom.asc")
        check(marker.delete())
        val retry = release(failure = true)
        object {
            val deliveryFailure = refused
            val planningFailure = planning
            val refusedWrites = afterRelease
            val planningWrites = afterPlanning
            val published = deliveredPom
            val draftReceipt = draftBeforeRetry
            val releaseHash = recordHash
            val uploads = delivered.uploads()
            val replayUploads = replay.uploads()
            val replayHeader = header
            val retryFailure = retry
        }
    } verify { result ->
        val reason = "Invalid or untrusted signature for central for sample:plugin:1 (jar)"
        result.deliveryFailure.assertRefused(reason)
        result.planningFailure.assertRefused(reason)
        result.refusedWrites.assertIsEqualTo(emptyList())
        result.planningWrites.assertIsEqualTo(emptyList())
        result.published.assertIsEqualTo(true)
        result.uploads.assertIsEqualTo(listOf(":libraries:other:publishMainPublicationToInitialRepository"))
        result.replayUploads.assertIsEqualTo(emptyList())
        val expected = "signed-v1\t${result.releaseHash}\t${ring.sha256()}"
        result.replayHeader.assertIsEqualTo(expected)
        result.draftReceipt.first().assertIsEqualTo(expected)
        result.retryFailure.assertRefused("Missing signature at staging for sample.example:sample.example.gradle.plugin:1 (pom)")
        fileUnderProject("build/selective/delivery.tsv").exists().assertIsEqualTo(false)
        fileUnderProject("draft/delivery.tsv").readLines().assertIsEqualTo(result.draftReceipt)
    }

    @Test
    fun `the staging keyring blocks replay uploads from an untrusted producer even without delivery verification`() = setup(SignedRelease(verifyDelivery = false)) {
        prepare()
        signingKey(keys, "other", keys.resolve("other.gpg"))
        release()
        keys.resolve("other.asc").copyTo(keys.resolve("release.asc"), overwrite = true)
    } exercise {
        release(failure = true)
    } verify { result ->
        result.assertRefused("Invalid or untrusted signature for")
    }

    @Test
    fun `regenerated signatures resume interrupted staging and deliver once without rewriting the platform`() = setup(SignedRelease()) {
        prepare()
        interrupt.createNewFile()
        val failure = release(failure = true)
        check("interrupted signed plugin" in failure.output) { failure.output }
        interrupt.delete()
        staged.listFiles()!!.forEach { check(it.setLastModified(1000000L)) }
        val signature = File("$generated.asc")
        val signingSecond = signature.lastModified() / 1000
        check(signature.delete())
        Thread.sleep(((signingSecond + 1) * 1000 - System.currentTimeMillis()).coerceIn(0L, 1000L))
    } exercise {
        val original = snapshot()
        val retry = release()
        val replay = release()
        object {
            val before = original
            val uploads = retry.uploads()
            val repeated = replay.uploads()
            val staging = replay.tasks.filter { "ToSelectiveRepository" in it.path }.map { it.outcome }
        }
    } verify { result ->
        snapshot().assertIsEqualTo(result.before)
        val pom = staged.resolve("bom-2.pom")
        generated.readText().assertIsEqualTo(pom.readText())
        File("$generated.asc").readText().assertIsNotEqualTo(File("$pom.asc").readText())
        result.uploads.sorted().assertIsEqualTo(
            listOf(
                ":libraries:bom:publishMainPublicationToInitialRepository",
                ":plugins:plugin:publishExamplePluginMarkerMavenPublicationToInitialRepository",
                ":plugins:plugin:publishPluginMavenPublicationToInitialRepository",
                ":plugins:plugin:publishPlugins",
            ),
        )
        result.repeated.assertIsEqualTo(emptyList())
        result.staging.assertIsEqualTo(List(3) { TaskOutcome.SKIPPED })
        val delivered = fileUnderProject("draft/delivery.tsv").readLines().filter { "/2/" in it }.map {
            val (destination, path) = it.split('\t')
            fileUnderProject(destination.removePrefix("@") + "/" + path)
        }
        delivered.size.assertIsEqualTo(10)
        (delivered + generated + pom).forEach { payload ->
            verifySignature(payload).assertIsEqualTo(0, payload.path)
        }
    }

    private fun BuildResult.assertRefused(reason: String) {
        output.contains(reason).assertIsEqualTo(true, output)
        uploads().assertIsEqualTo(emptyList())
    }

    private fun BuildResult.uploads() = tasks.filter {
        ("ToInitialRepository" in it.path || it.path.endsWith(":publishPlugins")) && it.outcome == TaskOutcome.SUCCESS
    }.map { it.path }

    private fun releaseDelivery(policy: String = "approved", failure: Boolean = false) = runRoot("release", "-Pversion=2", "--stacktrace", "-PselectiveDelivery=$policy", failure = failure)

    private fun deliveryProject(changed: String?, signing: SignedRelease? = null) {
        uniformPortalRelease(signing)
        if (changed != null) changePlatform(changed)
        if (signing != null) {
            fileUnderProject("plugins/plugin/build.gradle.kts").appendText(
                """

                tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenRepository>().configureEach {
                    val signal = file("../../interrupt")
                    doFirst { if (signal.exists()) error("interrupted signed plugin") }
                }
                """,
            )
        }
        for (build in listOf("libraries", "plugins")) {
            val script = fileUnderProject("$build/build.gradle.kts")
            script.writeText(script.readText().replace("../../repo", "../../central") + "\ntasks.register(\"publish\") { dependsOn(subprojects.map { it.path + \":publish\" }) }")
        }
        fileUnderProject("plugins/plugin/build.gradle.kts").appendText(
            """

            val portal = tasks.register("publishPlugins") {
                val root = file("../..")
                val assigned = version.toString()
                doLast {
                    root.resolve("requests").appendText("sample.example:" + assigned + "\n")
                    if (root.resolve("reject").exists()) error("Portal rejected")
                    for (module in listOf("sample/plugin/", "sample/example/sample.example.gradle.plugin/")) {
                        root.resolve("repo/" + module + assigned).copyRecursively(root.resolve("portal/" + module + assigned))
                    }
                }
            }
            portal.get() // Plugin Publish realizes this task before the composite root applies Tagger.
            tasks.publish { dependsOn(portal) }
            """,
        )
        optIn("""selectivePublication(file("assets/release.record"), file("repo"), mapOf("central" to file("central"), "@portal" to file("portal")))""")
        localReleaseTasks()
        buildFile.appendText(
            """

            val publish = tasks.register("publish") {
                dependsOn(gradle.includedBuild("libraries").task(":publish"), gradle.includedBuild("plugins").task(":publish"))
            }
            val upload = tasks.register<Copy>("githubReleaseUpload") {
                from("build/selective/release.record", "build/selective/delivery.tsv")
                into("draft")
            }
            tasks.named("release") { onlyIf { !file("hold").exists() }; finalizedBy(publish, upload) }
            """,
        )
        runRoot("planSelectivePublication", "--candidate=2", *signing?.trust.orEmpty())
    }

    private fun File.sha256() = MessageDigest.getInstance("SHA-256").digest(readBytes()).toHexString()

    private fun deliveredUniformRelease(assets: File) {
        val record = fileUnderProject("previous.record").copyTo(assets.resolve("release.record"))
        val repo = projectDir("repo")
        assets.resolve("delivery.tsv").writeText(
            repo.walk().filter { it.extension in setOf("pom", "module", "jar") }
                .joinToString("\n", "delivered-v1\t${record.sha256()}\n") { "central\t${it.relativeTo(repo)}\t${it.sha256()}" },
        )
    }

    private inner class GitHubProject {
        val bin = projectDir("bin")
        val environment = fileUnderProject("github-env")
        val plan = fileUnderProject("build/selective/plan.tsv")
        val assets = projectDir("assets")
        fun runner(exports: Map<String, String> = emptyMap()) = GradleRunner.create().withProjectDir(testProjectDir)
            .withPluginClasspath(System.getProperty("fingerprint.plugins").split(File.pathSeparator).map(::File))
            .withEnvironment(System.getenv() + exports + mapOf("GITHUB_ENV" to environment.path, "GH_TOKEN" to "test", "PATH" to "$bin:${System.getenv("PATH")}"))
        fun planFrom(tag: String, task: String = "planSelectivePublication") = runner()
            .withArguments(task, "--candidate=4", "-Pprevious=$tag")

        val statuses = assets.resolve("statuses")
        val candidateTag = assets.resolve("candidate-tag")

        fun coordinated(vararg args: String) = runner().withArguments(
            "-Pversion=1.0.0",
            "-PselectiveKeyring=${fileUnderProject("keys/trusted.gpg")}",
            *args,
            "--no-watch-fs",
            "--no-configuration-cache",
        )

        fun prepareCoordinated() {
            git("init")
            newRevision()
            candidateTag.writeText("""{"object":{"type":"commit","sha":"${git("rev-parse", "HEAD")}"}}""")
            markerProjects()
            SignedRelease().prepareKeys()
            signPublications()
            for (build in listOf("plugins", "libraries")) {
                val script = fileUnderProject("$build/build.gradle.kts")
                script.writeText(script.readText().replace("version = \"1\"", "version = \"1.0.0\""))
            }
            optIn("""selectivePublication(file("previous.record"), file("repo"))""")
            publishUniformRelease("captureUniformRelease", "--uniform-version=1.0.0", ":plugins:plugin:publish")
            fileUnderProject("build/uniform.record").copyTo(fileUnderProject("previous.record"))
            deliveredUniformRelease(assets)
            replaceRecordAndDeliveryProof { it.replace("\tretain\tuniform release\t", "\tadvance\tchanged\t") }
            val archive = signedArchive()
            changePlatform("other")
            val sha = "a".repeat(40)
            statuses.writeText(
                """[[{"context":"distribution/1.0.0/Central","state":"success"},{"context":"distribution/1.0.0/Portal/sample.example","state":"success"}]]""",
            )
            writeProjectFile(
                "bin/gh",
                """
                #!/bin/sh
                case "$4" in
                  repos/owner/repo/git/ref/tags/1.0.0) echo '{"object":{"type":"commit","sha":"$sha"}}' ;;
                  repos/owner/repo/git/ref/tags/2.0.0) echo '{"object":{"type":"tag","sha":"${"c".repeat(40)}"}}' ;;
                  repos/owner/repo/git/tags/${"c".repeat(40)}) cat "$candidateTag" ;;
                  repos/owner/repo/releases/tags/1.0.0) echo '{"tag_name":"1.0.0","draft":false,"immutable":true,"prerelease":false,"published_at":"2026-01-01","id":1}' ;;
                  repos/owner/repo/releases/1/assets*) echo '[[{"name":"publications.zip","state":"uploaded","size":${archive.length()},"digest":"sha256:${archive.sha256()}","id":2}]]' ;;
                  repos/owner/repo/commits/$sha/statuses*) cat "$statuses" ;;
                  *) exit 1 ;;
                esac
                """,
            ).setExecutable(true)
            optIn(
                """
                val baseline = file("assets")
                selectivePublication(setOf("libraries", "plugins"), providers.provider {
                    com.zegreatrob.tools.archive.GitHubComparison("owner/repo", "1.0.0", "$sha", baseline)
                })
                """,
            )
            localReleaseTasks()
            buildFile.appendText(
                """
                tasks.named("tag") {
                    val directory = objects.directoryProperty().fileValue(file(findProperty("checkout") ?: "."))
                    extensions.extraProperties["workingDirectory"] = directory
                    extensions.extraProperties["versionProperty"] = objects.property(String::class.java)
                        .value(providers.gradleProperty("tagVersion").orElse(project.version.toString()))
                }
                val publish = tasks.register("githubRelease") {
                    dependsOn("tag")
                    doLast { println("published") }
                }
                tasks.named("release") {
                    finalizedBy(publish)
                    doLast { println("released") }
                }
                """,
            )
        }

        private fun git(vararg args: String): String {
            val command = ProcessBuilder("git", "-c", "user.name=Test", "-c", "user.email=test@example.org", *args)
                .directory(testProjectDir).redirectErrorStream(true).start()
            val output = command.inputStream.bufferedReader().use { it.readText() }
            check(command.waitFor() == 0) { output }
            return output.trim()
        }

        fun newRevision() = git("commit", "--allow-empty", "--no-gpg-sign", "-m", "new revision")

        private fun signedArchive(): File {
            val record = assets.resolve("release.record")
            val paths = assets.resolve("delivery.tsv").readLines().drop(1).map { it.split('\t')[1] }.sorted()
            val files = paths.associateWith { fileUnderProject("repo/$it").copyTo(assets.resolve("repository/$it")) }
            fun id(path: String) = path.split('/').dropLast(3).joinToString(".") + ":" + path.split('/').takeLast(3).first()
            val output = assets.resolve("publications.zip")
            ZipOutputStream(output.outputStream()).use { zip ->
                fun entry(name: String, bytes: ByteArray) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                }
                entry("release.record", record.readBytes())
                entry("origins.tsv", paths.map(::id).distinct().joinToString("") { "1.0.0\t$it\n" }.toByteArray())
                entry("files.tsv", paths.joinToString("") { "1.0.0\t${id(it)}\t$it\n" }.toByteArray())
                entry("staged.sha256", files.entries.joinToString("", prefix = "${record.sha256()}  release.record\n") { (path, file) -> "${file.sha256()}  $path\n" }.toByteArray())
                files.forEach { (path, file) ->
                    entry("repository/$path", file.readBytes())
                    val signature = fileUnderProject("repo/$path.asc").copyTo(File("$file.asc"))
                    entry("repository/$path.asc", signature.readBytes())
                }
            }
            return output
        }

        fun prepare() {
            changePlatformAfterPortableRelease("bom")
            deliveredUniformRelease(assets)
            writeProjectFile(
                "bin/gh",
                """
                #!/bin/sh
                test "${'$'}GH_TOKEN" = test || exit 1
                case "$2:$3" in
                  view:2) echo true ;;
                  view:1|view:1.1|view:3) echo false ;;
                  download:1|download:1.1) cp "assets/$5" "$7" ;;
                  download:3) cp "assets/$5" "$7"; echo attempt >> attempts; exit 1 ;;
                  *) exit 1 ;;
                esac
                """,
            ).setExecutable(true)
            optIn("""selectivePublication(property("previous").toString(), file("repo"), mapOf("central" to file("repo")))""")
        }

        fun exportComparison(): Map<String, String> {
            runner().withArguments("exportSelectiveComparison", "-Pprevious=1.1", "-Pversion=4").build()
            return environment.readLines().filter { it.isNotEmpty() }.associate { it.substringBefore('=') to it.substringAfter('=') }
        }

        fun planningWith(exports: Map<String, String>) = runner(exports)
            .withArguments("planSelectivePublication", "--candidate=4", "-Pprevious=1.1", "-Pversion=" + exports.getValue("FINGERPRINT_COMPARISON_VERSION"))

        fun replaceRecordAndDeliveryProof(transform: (String) -> String) {
            fun ByteArray.hash() = MessageDigest.getInstance("SHA-256").digest(this).toHexString()
            val record = assets.resolve("release.record")
            val payload = transform(record.readText().substringAfter('\n'))
            record.writeText("selective-release-v1\t${payload.toByteArray().hash()}\n$payload")
            val proof = assets.resolve("delivery.tsv")
            proof.writeText("delivered-v1\t${record.readBytes().hash()}\n" + proof.readText().substringAfter('\n'))
        }
    }

    @Test
    fun `planning rejects a different published record even at the exported comparison version`() = setup(GitHubProject()) {
        prepare()
        replaceRecordAndDeliveryProof { it.replaceFirst("1\n", "1.1\n") }
    } exercise {
        val exports = exportComparison()
        val incomplete = planningWith(exports - "FINGERPRINT_RECORD_SHA256").buildAndFail()
        planningWith(exports).build()
        val decisions = plan.readLines()
        replaceRecordAndDeliveryProof { it.replace("uniform release", "different reason") }
        val substituted = planningWith(exports).buildAndFail()
        object {
            val version = exports["FINGERPRINT_COMPARISON_VERSION"]
            val missingDigest = incomplete.output
            val matchingPlan = decisions
            val changedRecord = substituted.output
        }
    } verify { result ->
        result.version.assertIsEqualTo("1")
        result.missingDigest.contains("Missing FINGERPRINT_RECORD_SHA256").assertIsEqualTo(true, result.missingDigest)
        result.matchingPlan.any { it.startsWith("sample:other\t1\tretain") }.assertIsEqualTo(true, result.matchingPlan.toString())
        result.changedRecord.contains("Published release record changed after comparison export").assertIsEqualTo(true, result.changedRecord)
        plan.exists().assertIsEqualTo(false)
    }

    @Test
    fun `GitHub planning accepts published evidence and invalidates the plan on draft or failed download`() = setup(GitHubProject()) {
        prepare()
    } exercise {
        planFrom("1").build()
        val decisions = plan.readLines()
        val draft = planFrom("2", "planSelectivePub").buildAndFail()
        val stale = plan.exists()
        val failed = planFrom("3").buildAndFail()
        object {
            val assignments = decisions
            val draftOutput = draft.output
            val planSurvivedDraft = stale
            val failedOutput = failed.output
        }
    } verify { result ->
        result.assignments.any { it.startsWith("sample:other\t1\tretain") }.assertIsEqualTo(true, result.assignments.toString())
        result.draftOutput.contains("Release 2 is not published").assertIsEqualTo(true, result.draftOutput)
        result.planSurvivedDraft.assertIsEqualTo(false)
        result.failedOutput.contains("3 release.record unavailable after two attempts").assertIsEqualTo(true, result.failedOutput)
        fileUnderProject("attempts").readLines().size.assertIsEqualTo(2)
        plan.exists().assertIsEqualTo(false)
    }

    private fun planRelease(candidate: String) {
        changePlatformAfterInventoryRelease("bom")
        localReleaseTasks()
        runRoot("planSelectivePublication", "-Pversion=1", "--candidate=$candidate")
    }

    @Test
    fun `root version override cannot tag a different version from the staged candidate`() = setup(object {}) {
        planRelease(candidate = "2")
    } exercise {
        runRoot("release", "-Pversion=2", "-PoverrideVersion=3", "-PstageBeforeTag=true", failure = true)
    } verify { result ->
        result.output.contains("Root version 3 differs from planned candidate 2").assertIsEqualTo(true, result.output)
        result.tasks.assertIsEqualTo(emptyList())
    }

    @Test
    fun `snapshot release skips selective staging even without a plan`() = setup(object {}) {
        compositeSettings()
        optIn()
        buildFile.appendText("\ntasks.register(\"release\") { enabled = false }")
    } exercise {
        runRoot("release", "-Pversion=2-SNAPSHOT", "-PstageBeforeTag=true")
    } verify { result ->
        result.tasks.map { it.path to it.outcome }.assertIsEqualTo(listOf(":release" to TaskOutcome.SKIPPED))
    }

    @Test
    fun `a different release candidate stops before staging or tagging`() = setup(object {}) {
        planRelease(candidate = "2")
    } exercise {
        runRoot("release", "-Pversion=3", "-PstageBeforeTag=true", failure = true)
    } verify { mismatch ->
        mismatch.output.contains("Stale selective publication plan").assertIsEqualTo(true, mismatch.output)
        mismatch.tasks.assertIsEqualTo(emptyList())
    }

    @Test
    fun `an ordinary release leaves the planned candidate available to stage before tagging`() = setup(object {}) {
        planRelease(candidate = "2")
    } exercise {
        val ordinary = runRoot("release", "-Pversion=3")
        ordinary to runRoot("release", "-Pversion=2", "-PstageBeforeTag=true")
    } verify { (ordinary, selective) ->
        ordinary.tasks.map { it.path }.assertIsEqualTo(listOf(":tag", ":release"))
        selective.tasks.map { it.path }.filter { "ToSelectiveRepository" in it || it == ":tag" || it == ":release" }
            .assertIsEqualTo(
                listOf(
                    ":libraries:bom:publishMainPublicationToSelectiveRepository",
                    ":plugins:plugin:publishPluginMavenPublicationToSelectiveRepository",
                    ":tag",
                    ":release",
                ),
            )
        selective.output.contains("resolved sample:bom:2").assertIsEqualTo(true)
    }

    @Test
    fun `missing assignment names the managed coordinate instead of using the uniform version`() = setup(object {}) {
        writeProject(
            buildScript = """
            import com.zegreatrob.tools.publicationDependency
            plugins { id("com.zegreatrob.tools.fingerprint") }
            version = "1"
            fingerprintConfig { assignedVersions.set(mapOf("sample:plugin" to "2")) }
            publicationDependency("sample:missing")
            """,
        )
    } exercise {
        runRoot("help", failure = true)
    } verify { result ->
        result.output.contains("Missing selective publication assignment for sample:missing")
            .assertIsEqualTo(true, result.output)
    }

    @Test
    fun `advanced plugin publishes and injects the retained platform in an independent build`() = setup(object {}) {
        changePlatformAfterPortableRelease("bom")
        runRoot("planSelectivePublication", "--candidate=2")
        runRoot("stageSelectivePublication")
        fileUnderProject("build/selective/release.record").copyTo(fileUnderProject("previous.record"), overwrite = true)
        check(fileUnderProject("build/selective").deleteRecursively())
        writeProjectFile("plugins/plugin/src/main/resources/bom.txt", "\$bom")
        writeProjectFile(
            "plugins/plugin/src/main/java/sample/Example.java",
            """
            package sample;
            import org.gradle.api.*;
            public class Example implements Plugin<Project> {
                public void apply(Project project) {
                    try (var input = Example.class.getResourceAsStream("/bom.txt")) {
                        var dependencies = project.getDependencies();
                        dependencies.add("implementation", dependencies.platform(new String(input.readAllBytes())));
                    } catch (java.io.IOException e) { throw new RuntimeException(e); }
                }
            }
            """,
        )
        runRoot("planSelectivePublication", "--candidate=3")
        runRoot("stageSelectivePublication")
        writeProjectFile("consumer/settings.gradle", "")
        writeProjectFile(
            "consumer/build.gradle",
            """
            buildscript {
                repositories { maven { url = uri('../repo') } }
                dependencies { classpath 'sample:plugin:3' }
            }
            apply plugin: 'java'
            apply plugin: sample.Example
            repositories { maven { url = uri('../repo') } }
            """,
        )
    } exercise {
        consumerClasspath()
    } verify { consumer ->
        consumer.output.lines().filter { "sample:bom" in it }.map { it.substringAfter("sample:") }
            .assertIsEqualTo(listOf("bom:2"))
        fileUnderProject("repo/sample/plugin/3/plugin-3.pom").readLines().map { it.trim() }.filter { it.startsWith("<version>") }
            .assertIsEqualTo(listOf("<version>3</version>", "<version>2</version>"))
    }

    @Test
    fun `root stages the platform before the plugin and then the umbrella in the platform build`() = setup(object {}) {
        changePlatformAfterInventoryRelease("bom")
        fileUnderProject("libraries/other/build.gradle.kts").appendText(
            """

            dependencies { constraints { api(publicationDependency("sample:plugin")) } }
            """,
        )
    } exercise {
        runRoot("planSelectivePublication", "--candidate=2")
        runRoot("stageSelectivePublication", "--parallel")
    } verify { staged ->
        staged.tasks.map { it.path }.filter { "ToSelectiveRepository" in it }
            .assertIsEqualTo(
                listOf(
                    ":libraries:bom:publishMainPublicationToSelectiveRepository",
                    ":plugins:plugin:publishPluginMavenPublicationToSelectiveRepository",
                    ":libraries:other:publishMainPublicationToSelectiveRepository",
                ),
            )
        staged.output.contains("resolved sample:bom:2").assertIsEqualTo(true)
        fileUnderProject("repo/sample/plugin/2/plugin-2.pom").readLines().map { it.trim() }.filter { it.startsWith("<version>") }
            .assertIsEqualTo(listOf("<version>2</version>", "<version>2</version>"))
    }

    @Test
    fun `retry finishes an interrupted plugin upload without rewriting the platform and replay skips both`() = setup(object {
        val platform = testProjectDir.resolve("repo/sample/bom/2/bom-2.pom")
        val plugin = testProjectDir.resolve("repo/sample/plugin/2/plugin-2.jar")
        val interrupt = fileUnderProject("interrupt")
        val foreign = writeProjectFile("repo/.selective-foreign/file", "unrelated")
    }) {
        changePlatformAfterInventoryRelease("bom")
        fileUnderProject("plugins/plugin/build.gradle.kts").appendText(
            """

            tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenRepository>().configureEach {
                val signal = file("../../interrupt")
                doFirst {
                    if (signal.exists()) {
                        val partial = File(repository.url).resolve("sample/plugin/2/plugin-2.jar")
                        partial.parentFile.mkdirs()
                        partial.writeText("partial")
                        error("interrupted plugin upload")
                    }
                }
            }
            """,
        )
        writeProjectFile("consumer/settings.gradle", "")
        writeProjectFile(
            "consumer/build.gradle",
            """
            plugins { id 'java' }
            repositories { maven { url = uri('../repo') } }
            dependencies { implementation 'sample:plugin:+' }
            tasks.register('resolvePlugin', Copy) {
                from configurations.compileClasspath
                into 'resolved'
            }
            """,
        )
        runRoot("planSelectivePublication", "--candidate=2")
        interrupt.createNewFile()
        val failure = runRoot("stageSelectivePublication", failure = true)
        check("interrupted plugin upload" in failure.output) { failure.output }
        check(platform.setLastModified(1000000L))
        check(!plugin.exists())
        interrupt.delete()
    } exercise {
        val retry = runRoot("stageSelectivePublication")
        GradleRunner.create().withProjectDir(projectDir("consumer")).withArguments("resolvePlugin").build()
        retry to runRoot("stageSelectivePublication")
    } verify { (retry, replay) ->
        foreign.readText().assertIsEqualTo("unrelated")
        foreign.parentFile.parentFile.list().orEmpty().filter { it.startsWith(".selective-") }
            .assertIsEqualTo(listOf(".selective-foreign"))
        fileUnderProject("repo/sample/plugin/maven-metadata.xml").readLines().map { it.trim() }
            .filter { it.startsWith("<latest>") || it.startsWith("<version>") }
            .assertIsEqualTo(listOf("<latest>2</latest>", "<version>1</version>", "<version>2</version>"))
        platform.lastModified().assertIsEqualTo(1000000L)
        retry.task(":plugins:plugin:publishPluginMavenPublicationToSelectiveRepository")?.outcome
            .assertIsEqualTo(TaskOutcome.SUCCESS)
        plugin.readBytes().contentEquals(fileUnderProject("consumer/resolved/plugin-2.jar").readBytes())
            .assertIsEqualTo(true)
        replay.tasks.filter { "ToSelectiveRepository" in it.path }.map { it.outcome }
            .assertIsEqualTo(listOf(TaskOutcome.SKIPPED, TaskOutcome.SKIPPED))
    }

    @Test
    fun `default staging rejects a changed retained main resource before parallel uploads`() = staleInput("assets/a.txt")

    @Test
    fun `strict staging rejects a changed retained generator template before parallel uploads`() = staleInput("templates/g.txt", strict)

    private val strict = "-PstrictSelectiveInputs=true"

    private fun prepareRetainedPlugin() {
        writeProjectFile("plugins/plugin/assets/a.txt", "before")
        writeProjectFile("plugins/plugin/templates/g.txt", "before")
        changePlatformAfterPortableRelease(
            "other",
            pluginInputs = """

                sourceSets.main { resources.srcDir("assets") }
                val generate = tasks.register<Copy>("generate") {
                    from("templates")
                    into(layout.buildDirectory.dir("generated"))
                }
                tasks.jar { from(generate) }
            """,
        )
    }

    private fun staleInput(path: String, vararg mode: String) = setup(object {
        val plugin = projectDir("plugins/plugin")
        val jar = plugin.resolve("build/libs/plugin-1.jar")
        val module = plugin.resolve("build/publications/pluginMaven/module.json")
        val plan = fileUnderProject("build/selective/plan.tsv")
        fun action() = plan.readLines().single { it.startsWith("sample:plugin\t") }.split('\t')[2]
        fun content() = java.util.zip.ZipFile(jar).use { zip ->
            zip.getInputStream(zip.getEntry(File(path).name)).bufferedReader().readText()
        }
        fun checksum() = MessageDigest.getInstance("SHA-256").digest(jar.readBytes()).joinToString("") { "%02x".format(it) }
        fun repository() = projectDir("repo").walk().filter { it.isFile }.associateWith { it.readBytes().toList() }
    }) {
        prepareRetainedPlugin()
        runRoot("planSelectivePublication", "--candidate=2", *mode)
        check(action() == "retain")
        check(plan.readLines().any { it.startsWith("sample:other\t2\tadvance\t") })
        check(content() == "before" && checksum() in module.readText())
        plugin.resolve(path).writeText("after")
    } exercise {
        val original = checksum()
        val before = repository()
        val rejected = runRoot("stageSelectivePublication", "--parallel", "--continue", *mode, failure = true)
        val after = repository()
        runRoot("planSelectivePublication", "--candidate=2", *mode)
        object {
            val failure = rejected
            val untouched = before == after
            val previous = original
        }
    } verify { result ->
        result.failure.assertStaleInput(path)
        result.untouched.assertIsEqualTo(true)
        content().assertIsEqualTo("after")
        checksum().assertIsNotEqualTo(result.previous)
        module.readText().contains(checksum()).assertIsEqualTo(true)
        action().assertIsEqualTo("advance")
    }

    private fun BuildResult.assertStaleInput(path: String) {
        output.contains(":plugins:plugin $path").assertIsEqualTo(true, output)
        output.contains("Run planSelectivePublication again").assertIsEqualTo(true)
        tasks.filter { "ToSelectiveRepository" in it.path }.assertIsEqualTo(emptyList())
    }

    @Test
    fun `strict staging cannot verify an unreadable retained resource`() = setup(object {
        val asset = writeProjectFile("plugins/plugin/assets/a.properties", "label=before")
    }) {
        prepareRetainedPlugin()
        runRoot("planSelectivePublication", "--candidate=2", strict)
        check(asset.setReadable(false, false))
    } exercise {
        runRoot("stageSelectivePublication", strict, "--parallel", failure = true)
    } verifyAnd { result ->
        result.assertStaleInput("assets/a.properties")
    } teardown {
        asset.setReadable(true)
    }

    @Test
    fun `adding a file to a declared tree blocks parallel staging`() = changedTree("specs/two.txt") {
        writeProjectFile("plugins/plugin/specs/two.txt", "two")
    }

    @Test
    fun `removing the last file from a declared tree blocks parallel staging`() = changedTree("specs/one.txt") {
        check(it.delete())
    }

    private fun changedTree(path: String, change: (File) -> Unit) = setup(object {
        val first = writeProjectFile("plugins/plugin/specs/one.txt", "one")
    }) {
        changePlatformAfterInventoryRelease("other", pluginInputs = "extra[\"selectivePublicationInputs\"] = fileTree(\"specs\")")
        runRoot("planSelectivePublication", "--candidate=2", strict)
        change(first)
    } exercise {
        runRoot("stageSelectivePublication", strict, "--parallel", failure = true)
    } verify { result ->
        result.assertStaleInput(path)
        testProjectDir.resolve("repo/sample/other/2").exists().assertIsEqualTo(false)
    }

    @Test
    fun `strict replay from clean build directories stages only the independent advance`() = setup(object {}) {
        prepareRetainedPlugin()
        runRoot("planSelectivePublication", "--candidate=2", strict)
        listOf("libraries", "plugins", "libraries/bom", "libraries/other", "plugins/plugin").forEach {
            check(testProjectDir.resolve("$it/build").deleteRecursively())
        }
    } exercise {
        runRoot("stageSelectivePublication", strict, "--parallel")
    } verify { result ->
        result.tasks.map { it.path }.filter { it.startsWith(":plugins:plugin:") || it.startsWith(":libraries:bom:") }
            .assertIsEqualTo(emptyList())
        result.task(":libraries:other:publishMainPublicationToSelectiveRepository")?.outcome
            .assertIsEqualTo(TaskOutcome.SUCCESS)
        fileUnderProject("repo/sample/other/2/other-2.pom").readText().contains("<version>2</version>").assertIsEqualTo(true)
    }

    @Test
    fun `opting out skips extra files only after replanning and preserves the source guard`() = setup(object {
        val optOut = "-PstrictSelectiveInputs=false"
    }) {
        prepareRetainedPlugin()
        runRoot("planSelectivePublication", "--candidate=2", strict)
    } exercise {
        val downgrade = runRoot("stageSelectivePublication", optOut, failure = true)
        runRoot("planSelectivePublication", "--candidate=2", optOut)
        writeProjectFile("plugins/plugin/assets/a.txt", "after")
        val testResource = writeProjectFile("plugins/plugin/src/test/resources/test.txt", "unplanned")
        val edited = runRoot("stageSelectivePublication", optOut, failure = true)
        check(testResource.delete())
        val staged = runRoot("stageSelectivePublication", optOut)
        object {
            val rejected = downgrade
            val sourceChange = edited
            val replay = staged
        }
    } verify { result ->
        result.rejected.output.contains("same strictSelectiveInputs").assertIsEqualTo(true)
        result.sourceChange.output.contains("Stale selective publication plan").assertIsEqualTo(true)
        result.replay.task(":libraries:other:publishMainPublicationToSelectiveRepository")?.outcome
            .assertIsEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `strict staging still rejects a dependency script edit with unchanged authored resources`() = setup(object {}) {
        prepareRetainedPlugin()
        runRoot("planSelectivePublication", "--candidate=2", strict)
        fileUnderProject("plugins/plugin/build.gradle.kts").appendText("\ndependencies { runtimeOnly(\"sample:external:2\") }")
    } exercise {
        runRoot("stageSelectivePublication", strict, "--parallel", failure = true)
    } verify { result ->
        result.output.contains("Stale selective publication plan").assertIsEqualTo(true, result.output)
        result.tasks.filter { "ToSelectiveRepository" in it.path }.assertIsEqualTo(emptyList())
    }

    @Test
    fun `source changes after planning stop staging before any upload`() = setup(object {}) {
        changePlatformAfterInventoryRelease("bom")
        runRoot("planSelectivePublication", "--candidate=2")
        writeProjectFile("plugins/plugin/src/main/resources/build/new.txt", "unplanned content")
    } exercise {
        runRoot("stageSelectivePublication", failure = true)
    } verify { result ->
        result.output.contains("Stale selective publication plan").assertIsEqualTo(true, result.output)
        result.tasks.filter { "ToSelectiveRepository" in it.path }.assertIsEqualTo(emptyList())
    }

    @Test
    fun `a failed transitive platform upload blocks the plugin and tagging even with continue enabled`() = setup(object {}) {
        changePlatformAfterInventoryRelease("other")
        fileUnderProject("libraries/bom/build.gradle.kts").appendText(
            """

            dependencies { constraints { api(project(":other")) } }
            """,
        )
        fileUnderProject("libraries/other/build.gradle.kts").appendText(
            """

            tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenRepository>().configureEach { doFirst { error("platform upload failed") } }
            """,
        )
        localReleaseTasks()
        runRoot("planSelectivePublication", "--candidate=2")
    } exercise {
        runRoot("release", "-Pversion=2", "-PstageBeforeTag=true", "--continue", failure = true)
    } verify { result ->
        result.task(":libraries:other:publishMainPublicationToSelectiveRepository")?.outcome
            .assertIsEqualTo(TaskOutcome.FAILED, result.output)
        result.tasks.map { it.path }.filter { it.startsWith(":plugins:plugin:") || it == ":tag" }.assertIsEqualTo(emptyList())
    }

    @Test
    fun `listing tasks ignores invalid release settings and preserves the plan`() = setup(object {}) {
        changePlatformAfterInventoryRelease("bom")
    } exercise {
        runRoot("planSelectivePublication", "--candidate=2")
        runRoot("tasks", "--all", "-PstrictSelectiveInputs=TRUE")
        runRoot("stageSelectivePublication")
    } verify { staged ->
        staged.task(":stageSelectivePublication")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `staging without a plan directs the owner to plan first`() = setup(object {}) {
        compositeSettings()
        optIn()
    } exercise {
        runRoot("stageSelectivePublication", failure = true)
    } verify { result ->
        result.output.contains("Missing selective publication plan. Run planSelectivePublication first.")
            .assertIsEqualTo(true, result.output)
    }

    private fun localReleaseTasks() {
        buildFile.appendText(
            """

            findProperty("overrideVersion")?.let { version = it }
            val tag = tasks.register("tag") { doLast { println("tagging") } }
            tasks.register("release") { dependsOn(tag) }
            """,
        )
    }

    private fun compositeSettings() {
        settingsFile.writeText("includeBuild(\"plugins\")\nincludeBuild(\"libraries\")")
        writeProjectFile("libraries/settings.gradle.kts", "include(\"bom\", \"other\")")
        writeProjectFile("plugins/settings.gradle.kts", "include(\"plugin\")")
        projectDir("plugins/plugin")
        projectDir("libraries/bom")
        projectDir("libraries/other")
    }

    private fun uniformProjects(pluginInputs: String = "") {
        compositeSettings()
        for (build in listOf("libraries", "plugins")) {
            writeProjectFile(
                "$build/build.gradle.kts",
                """
                plugins { id("com.zegreatrob.tools.fingerprint") }
                allprojects { group = "sample"; version = "1" }
                subprojects {
                    pluginManager.withPlugin("maven-publish") {
                        extensions.configure<PublishingExtension> { repositories.maven { name = "Initial"; url = uri("../../repo") } }
                    }
                }
                """,
            )
        }
        for (name in listOf("bom", "other")) {
            writeProjectFile(
                "libraries/$name/build.gradle.kts",
                """
                import com.zegreatrob.tools.publicationDependency
                plugins { `java-platform`; `maven-publish` }
                publishing { publications.create<MavenPublication>("main") { from(components["javaPlatform"]) } }
                """,
            )
        }
        writeProjectFile(
            "plugins/plugin/build.gradle.kts",
            """
            import com.zegreatrob.tools.publicationDependency
            plugins { `java-gradle-plugin`; `maven-publish` }
            repositories.maven { url = uri("../../repo") }
            configurations.configureEach { resolutionStrategy.useGlobalDependencySubstitutionRules = false }
            val bom = publicationDependency("sample:bom")
            dependencies { implementation(platform(bom)) }
            if (hasProperty("initialRelease")) {
                val platform = gradle.parent!!.includedBuild("libraries").task(":bom:publish")
                tasks.compileJava { dependsOn(platform) }
            }
            tasks.processResources {
                inputs.property("bom", bom)
                filesMatching("bom.txt") { expand("bom" to bom) }
            }
            tasks.jar {
                val graph = configurations.compileClasspath.get().incoming.resolutionResult
                doFirst { graph.allComponents.forEach { println("resolved " + it.id.displayName) } }
            }
            """,
        )
        if (pluginInputs.isNotEmpty()) fileUnderProject("plugins/plugin/build.gradle.kts").appendText("\n" + pluginInputs.trimIndent())
    }

    private fun markerProjects() {
        uniformProjects()
        fileUnderProject("plugins/plugin/build.gradle.kts").appendText(
            """

        gradlePlugin { plugins.create("example") { id = "sample.example"; implementationClass = "sample.Example" } }
        """,
        )
    }

    private fun signPublications() {
        for (path in listOf("libraries/bom", "libraries/other", "plugins/plugin")) {
            fileUnderProject("$path/build.gradle.kts").appendText(
                """

                publishing.publications.withType<MavenPublication>().configureEach {
                    if (name.endsWith("PluginMarkerMaven")) pom.name.set("Producer")
                }
                apply(plugin = "signing")
                extensions.configure<SigningExtension> {
                    useInMemoryPgpKeys(file("../../keys/release.asc").readText(), "")
                    sign(publishing.publications)
                }
                """,
            )
        }
    }

    private fun configurePortalPublishers() {
        writeProjectFile("plugins/settings.gradle.kts", """include("action", "logs")""")
        val template = fileUnderProject("plugins/plugin/build.gradle.kts").readText()
        for (name in listOf("action", "logs")) {
            writeProjectFile(
                "plugins/$name/build.gradle.kts",
                template.replace("`java-gradle-plugin`", """id("com.gradle.plugin-publish") version "2.2.1" """)
                    .replace("sample.example", "sample.$name") + """
                gradlePlugin {
                    website.set("https://example.org")
                    vcsUrl.set("https://example.org/repo")
                    plugins.configureEach {
                        displayName = "Example"
                        description = "Example plugin"
                        tags.add("example")
                    }
                }
                """,
            )
            writeProjectFile("plugins/$name/src/main/java/sample/Example.java", "package sample; public class Example implements org.gradle.api.Plugin<org.gradle.api.Project> { public void apply(org.gradle.api.Project p) {} }")
        }
    }

    // Only version 1 supplies its own BOM prerequisite. Later builds must follow the selective plan.
    private fun publishUniformRelease(vararg tasks: String) = runRoot("-PinitialRelease=true", ":libraries:other:publish", *tasks)

    private fun uniformPortalRelease(signing: SignedRelease?) {
        markerProjects()
        if (signing != null) signPublications()
        publishUniformRelease(":plugins:plugin:publish")
        capturePortalRelease(signing)
    }

    private fun capturePortalRelease(signing: SignedRelease?) {
        projectDir("repo").copyRecursively(projectDir("central"))
        projectDir("repo").copyRecursively(projectDir("portal"))
        optIn("""selectivePublication(file("assets/release.record"), file("repo"), mapOf("central" to file("central"), "@portal" to file("portal")))""")
        runRoot("captureUniformRelease", "--uniform-version=1", *signing?.trust.orEmpty())
        fileUnderProject("build/uniform.record").copyTo(fileUnderProject("assets/release.record"))
        fileUnderProject("build/delivery.tsv").copyTo(fileUnderProject("assets/delivery.tsv"))
    }

    private fun changePlatformAfterPortableRelease(changed: String, pluginInputs: String = "") {
        uniformProjects(pluginInputs)
        optIn("""selectivePublication(file("previous.record"), file("repo"))""")
        publishUniformRelease("captureUniformRelease", "--uniform-version=1", ":plugins:plugin:publish")
        fileUnderProject("build/uniform.record").copyTo(fileUnderProject("previous.record"))
        changePlatform(changed)
    }

    private fun changePlatformAfterInventoryRelease(changed: String, pluginInputs: String = "") {
        uniformProjects(pluginInputs)
        publishUniformRelease(":libraries:generatePublicationFingerprints", ":plugins:generatePublicationFingerprints", ":plugins:plugin:publish")
        for (build in listOf("libraries", "plugins")) {
            fileUnderProject("$build/build/publication-fingerprints.tsv").copyTo(fileUnderProject("previous/$build.tsv"))
        }
        optIn()
        changePlatform(changed)
    }

    private fun changePlatform(changed: String) {
        fileUnderProject("libraries/$changed/build.gradle.kts").appendText("\ndependencies { constraints { api(\"sample:external:1\") } }")
    }

    private fun optIn(declaration: String = """selectivePublication(file("previous"), file("repo"), uniformVersion = "1")""") {
        writeBuild(
            """
            import com.zegreatrob.tools.selectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { includedBuilds.set(setOf("plugins", "libraries")) }
            $declaration
            """,
        )
    }
}
