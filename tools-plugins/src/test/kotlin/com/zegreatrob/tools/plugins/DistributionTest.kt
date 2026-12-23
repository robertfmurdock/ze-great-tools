package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.DeliveryEvidence
import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.PublishedDelivery
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class DistributionTest {
    @TempDir lateinit var directory: File

    @Test
    fun githubUploadsCannotAuthorizeReuseUntilFailedNpmDeliveryIsRecovered() = setup(object {
        val digger = CliVersion("2.0.0", "b".repeat(64))
        val jvm = "digger-cli-2.0.0-jvm.zip"
        val linux = "digger-2.0.0-linux-x64.zip"
        val sha = "f".repeat(64)
        val listing = """{"tag_name":"2.0.0","draft":false,"assets":[
            {"name":"$jvm","id":1,"state":"uploaded","digest":"sha256:$sha"},
            {"name":"$linux","id":2,"state":"uploaded","digest":"sha256:$sha"}]}"""
        val registry = mutableSetOf<String>()
    }) {
        directory.resolve("cli-versions.tsv").writeText(
            "cli-versions-v3\t2.0.0\n" +
                "tagger\tretained\t1.0.0\t1.0.0\t${"a".repeat(64)}\n" +
                "digger\tselected\t2.0.0\t2.0.0\t${digger.fingerprint}\n" +
                "work-cards\tselected\t2.0.0\t2.0.0\t${"c".repeat(64)}\n",
        )
        directory.resolve("$jvm.sha256").writeText(sha)
        directory.resolve("$linux.sha256").writeText(sha)
        directory.resolve("digger-cli-js.tgz").writeText("original")
    } exercise {
        fun verifyOrigin() = runCatching {
            verifyCliOrigin("digger", digger, listing, directory::resolve) { name, version, file ->
                "$name@$version" in registry && file.readText() == "original"
            }
        }
        val before = verifyOrigin()
        registry.add("digger@2.0.0")
        val recovered = verifyOrigin()
        directory.resolve("$linux.sha256").writeText("0".repeat(64))
        Triple(before, recovered, verifyOrigin())
    } verify { (before, recovered, corrupt) ->
        assertEquals("Recover npm delivery of digger@2.0.0 before reuse", before.exceptionOrNull()?.message)
        assertEquals(Result.success(Unit), recovered)
        assertEquals("Wrong checksum for $linux", corrupt.exceptionOrNull()?.message)
    }

    @Test
    fun retryUsesOnlyVerifiedSelectedTarballsEvenIfAStalePackageRemains() = setup(object {
        val plan = directory.resolve("cli-versions.tsv").apply {
            writeText(
                "cli-versions-v1\t2.0.0\n" +
                    "tagger\tretained\t1.0.0\t1.0.0\t${"a".repeat(64)}\n" +
                    "digger\tselected\t2.0.0\t2.0.0\t${"b".repeat(64)}\n" +
                    "work-cards\tselected\t2.0.0\t2.0.0\t${"c".repeat(64)}\n",
            )
        }
        val versions = directory.resolve("publication-versions.tsv").apply { writeText("publication-versions-v1\t2.0.0\n") }
        val digger = directory.resolve("digger-cli-js.tgz").apply { writeText("already published") }
        val cards = directory.resolve("work-cards-js.tgz").apply { writeText("retry") }
        val notes = directory.resolve("cli-downloads.md").apply { writeText("links") }
        val requested = mutableListOf<String>()
    }) {
        directory.resolve("tagger-cli-js.tgz").writeText("stale")
        val assets = listOf(plan, versions, digger, cards, notes).mapIndexed { index, file ->
            """{"name":"${file.name}","state":"uploaded","id":$index,"digest":"sha256:${file.digest()}"}"""
        }
        directory.resolve("release.json").writeText("""{"tag_name":"2.0.0","draft":false,"assets":$assets}""")
    } exercise {
        StagedRelease(directory, "2.0.0").missingNpm { name, version, _ ->
            requested.add("$name@$version")
            name == "digger"
        }
    } verify { missing ->
        assertEquals(listOf("digger@2.0.0", "work-cards@2.0.0"), requested)
        assertEquals(listOf(cards), missing)
    }

    @Test
    fun missingCliRecordOnAReleaseWithDownloadNotesCannotTriggerLegacyPublication() = setup(object {
        val listing = """{"assets":[{"name":"cli-downloads.md"}]}"""
    }) exercise {
        runCatching { listing.hasCliPlan() }
    } verify { result ->
        assertEquals("Incomplete CLI release metadata", result.exceptionOrNull()?.message)
    }

    @Test
    fun interruptedNpmDeliverySkipsMatchingBytesAndOnlyAcceptsDefiniteAbsence() = setup(object {
        val file = directory.resolve("work-cards-js.tgz").apply { writeText("tarball") }
        val hash = "WBQM9fuLkpBn60cFcU9GUnOBEyhwVxbOpyle0gD/abK/W01QtcFtEsDGj3RZYWrpP2UxasHjQ2plCE6FrzLYdg=="
        val registry = """{"name":"@continuous-excellence/work-cards","version":"2.0.0","dist":{"integrity":"sha512-$hash"}}"""
        val responses = listOf(200 to registry, 404 to "{}", 200 to registry.replace(hash, "different"), 503 to "{}")
    }) exercise {
        responses.map { (status, body) -> runCatching { npmPublished("work-cards", "2.0.0", file, status, body) }.getOrNull() }
    } verify { published ->
        assertEquals(listOf(true, false, null, null), published)
    }

    @Test
    fun unchangedReleaseLinksToOriginalChecksumsAndRequiresNoNpmDownloads() = setup(object {
        val inputs = mapOf("tagger" to "a".repeat(64), "digger" to "b".repeat(64), "work-cards" to "c".repeat(64))
        val versions = PublicationVersions("2.0.0", emptyMap())
    }) exercise {
        val plan = cliPlan(versions.release, inputs, cliPlan("1.0.0", inputs, null))
        versions.assetsFor(Destination.Npm, plan) to plan.downloads()
    } verify { (assets, notes) ->
        assertEquals(emptyList(), assets)
        val links = notes.lines().filter { it.endsWith(".sha256)") }.map { it.substringAfter("/download/").removeSuffix(")") }
        assertEquals(
            listOf(
                "1.0.0/tagger-cli-1.0.0-jvm.zip.sha256",
                "1.0.0/tagger-1.0.0-linux-x64.zip.sha256",
                "1.0.0/digger-cli-1.0.0-jvm.zip.sha256",
                "1.0.0/digger-1.0.0-linux-x64.zip.sha256",
                "1.0.0/work-cards-1.0.0.zip.sha256",
                "1.0.0/work-cards-1.0.0-linux-x64.zip.sha256",
            ),
            links,
        )
    }

    private fun legacyPlan() = readCliPlan(
        "9.9.5",
        "cli-versions-v1\t9.9.5\n" +
            "tagger\tselected\t9.9.5\t9.9.5\tc5805c1f7269ca4224241fe2e0841e18378dded1ee08ef7b23270586a18c249c\n" +
            "digger\tselected\t9.9.5\t9.9.5\t561bc30d7b65478e0c5ae11c022e6a6c9813f81121f3e703587633b851a3e7f8\n" +
            "work-cards\tselected\t9.9.5\t9.9.5\t096ab5ce85d9e5b82d724356ba804866cd23e1b6a689c741f9fc04593ba6b3ca\n",
    )

    @Test
    fun legacyOriginCannotBackACurrentRecordWithTheSameHash() = setup(object {
        val origin = legacyPlan()
        val sha = "f".repeat(64)
        val assets = CliAssets("digger", origin.release)
        val zips = listOf(assets.jvm, assets.linux)
        val listing = """{"tag_name":"9.9.5","draft":false,"assets":[
            {"name":"${assets.jvm}","id":1,"state":"uploaded","digest":"sha256:$sha"},
            {"name":"${assets.linux}","id":2,"state":"uploaded","digest":"sha256:$sha"}]}"""
    }) {
        directory.resolve("cli-versions.tsv").writeText(origin.record())
        zips.forEach { directory.resolve("$it.sha256").writeText(sha) }
        directory.resolve(assets.npm).writeText("original")
    } exercise {
        runCatching {
            verifyCliOrigin("digger", origin.commands.getValue("digger"), listing, directory::resolve) { _, _, _ -> true }
        }
    } verify { result ->
        assertEquals("Invalid origin for digger", result.exceptionOrNull()?.message)
    }

    @Test
    fun legacyCliHashesCannotAuthorizeReuseEvenWhenTheyMatch() = setup(object {
        val legacy = legacyPlan()
    }) exercise {
        cliPlan("9.9.6", legacy.commands.mapValues { it.value.fingerprint }, legacy)
    } verify { plan ->
        assertEquals(setOf("tagger", "digger", "work-cards"), plan.selected)
    }

    @Test
    fun stagedV2HashesRemainReadableForRetryButCannotAuthorizeReuse() = setup(object {
        val record = "cli-versions-v2\t9.9.6\n" +
            "tagger\tselected\t9.9.6\t9.9.6\t7f4a8723fff1f5d6d65e667be836eb0db3924f441769ea0009f7e7798f239810\n" +
            "digger\tselected\t9.9.6\t9.9.6\t0d6c8901fd4a33dfe743df823d4d8a15f078834fce8e9ec80c0a4f851a7d471f\n" +
            "work-cards\tselected\t9.9.6\t9.9.6\taef37df684c157cf83e0856dc6604983de3419807c9f4c6b354b9780727ccd39\n"
    }) exercise {
        val staged = readCliPlan("9.9.6", record)
        staged.record() to cliPlan("9.9.7", staged.commands.mapValues { it.value.fingerprint }, staged)
    } verify { (retry, next) ->
        assertEquals(record, retry)
        assertEquals(setOf("tagger", "digger", "work-cards"), next.selected)
        assertEquals("cli-versions-v3\t9.9.7", next.record().lineSequence().first())
    }

    @Test
    fun onlyChangedDiggerNeedsANewTarballAfterTwoSkippedReleases() = setup(object {
        val versions = PublicationVersions("4.0.0", emptyMap())
        val original = mapOf("tagger" to "a".repeat(64), "digger" to "b".repeat(64), "work-cards" to "c".repeat(64))
        val current = original + ("digger" to "d".repeat(64))
    }) exercise {
        val first = cliPlan("1.0.0", original, null)
        val second = cliPlan("2.0.0", original, first)
        val third = cliPlan("3.0.0", original, second)
        val next = cliPlan(versions.release, current, third)
        val saved = readCliPlan(versions.release, next.record())
        saved.commands.mapValues { it.value.origin } to versions.assetsFor(Destination.Npm, saved)
    } verify { (origins, assets) ->
        assertEquals(mapOf("tagger" to "1.0.0", "digger" to "4.0.0", "work-cards" to "1.0.0"), origins)
        assertEquals(listOf("digger-cli-js.tgz"), assets)
    }

    @Test
    fun distributionChildKeepsProvenanceAndGitHubAccessWithoutPublisherSecrets() = setup(object {
        val command = ProcessBuilder("env").apply {
            environment().clear()
            environment()["SONATYPE_USERNAME"] = "central-user"
            environment()["SONATYPE_PASSWORD"] = "central-password"
            environment()["GRADLE_PUBLISH_KEY"] = "portal-key"
            environment()["GRADLE_PUBLISH_SECRET"] = "portal-secret"
            environment()["ORG_GRADLE_PROJECT_signingKey"] = "signing-key"
            environment()["ORG_GRADLE_PROJECT_signingPassword"] = "signing-password"
            environment()["ACTIONS_ID_TOKEN_REQUEST_TOKEN"] = "provenance"
            environment()["GH_TOKEN"] = "release"
        }
    }) exercise {
        val process = command.startDistributionProcess()
        val values = process.inputStream.bufferedReader().use { it.readLines() }
        process.waitFor() to values.toSet()
    } verify { (exit, values) ->
        assertEquals(0, exit)
        assertEquals(setOf("ACTIONS_ID_TOKEN_REQUEST_TOKEN=provenance", "GH_TOKEN=release"), values)
    }

    @Test
    fun retainedDashboardNeedsNoArchiveAtTheLaterTag() = setup(object {
        val versions = PublicationVersions("3.0.0", mapOf(dashboard to Version("1.0.0", "1.0.0")))
    }) exercise {
        versions.assetsFor(Destination.Dashboard)
    } verify { assets ->
        assertEquals(emptyList(), assets)
    }

    @Test
    fun selectedLibraryAndRetainedPluginDoNotRequireEachOthersArchives() = setup(object {
        val versions = PublicationVersions(
            "2.0.0",
            mapOf(
                Publication(Channel.Central, "group:library") to Version("2.0.0", "2.0.0"),
                Publication(Channel.Portal, "example.plugin") to Version("1.0.0", "1.0.0"),
                dashboard to Version("2.0.0", "2.0.0"),
            ),
        )
    }) exercise {
        Destination.entries.associateWith { versions.assetsFor(it) }
    } verify { assets ->
        assertEquals(listOf("central.zip"), assets[Destination.Central])
        assertEquals(listOf("publication-fingerprints.tsv"), assets[Destination.Portal])
        assertEquals(listOf("dashboard-test-summary-2.0.0.jar"), assets[Destination.Dashboard])
        assertEquals(listOf("tagger-cli-js.tgz", "digger-cli-js.tgz", "work-cards-js.tgz"), assets[Destination.Npm])
    }

    @Test
    fun missingPublisherCannotConfirmSelectedPortalVersion() = setup(object {
        val selected = setOf("example.present", "example.missing")
        val tasks = mapOf("example.present" to "publishPresent", "example.retained" to "publishRetained")
    }) exercise {
        runCatching { portalPublishers(selected, tasks) }
    } verify { result ->
        assertEquals("Missing Portal publishers: [example.missing]", result.exceptionOrNull()?.message)
    }

    @Test
    fun partialDeliveryOverridesDeferralOnlyForTheAttemptedItems() = setup(object {
        val response = """
            [[
              {"context":"distribution/1.0.0/Portal/example","state":"success"},
              {"context":"distribution/1.0.0/Portal/cleared","state":"pending","description":"Tools Portal retry cleared"},
              {"context":"distribution/1.0.0/Central/group:app","state":"pending"},
              {"context":"distribution/1.0.0/Central","state":"pending","description":"Deferred by Tools quota pause"},
              {"context":"distribution/1.0.0/Portal","state":"pending","description":"Deferred by Tools quota pause"}
            ],[
              {"context":"distribution/1.0.0/Portal/example","state":"pending"}
            ]]
        """.trimIndent()
    }) exercise {
        val history = deliveryHistory("1.0.0", response)
        listOf(
            history.state(Channel.Portal, "example"),
            history.state(Channel.Portal, "another"),
            history.state(Channel.Portal, "cleared"),
            history.state(Channel.Central, "group:app"),
            history.state(Channel.Central, "group:base"),
            deliveryHistory("1.0.0", "[[]]").state(Channel.Central, "group:base"),
        )
    } verify { states ->
        assertEquals(listOf("success", "deferred", "cleared", "pending", "deferred", null), states)
    }

    @Test
    fun oneClearanceAllowsOnlyOnePortalAttemptEvenInTheSamePlan() = setup(object {
        val evidence = DeliveryEvidence(null, mapOf("plugin" to DeliveryState.CLEARED))
        val writes = mutableListOf<DeliveryState>()
    }) exercise {
        val plan = PublishedDelivery.portal(setOf("plugin"), evidence, fresh = false)
        plan.begin("plugin") { _, state -> writes.add(state) }
        runCatching { plan.begin("plugin") { _, state -> writes.add(state) } }
    } verify { duplicate ->
        assertEquals(listOf(DeliveryState.PENDING), writes)
        assertEquals("Plugin plugin already attempted", duplicate.exceptionOrNull()?.message)
    }

    @Test
    fun portalClearanceCannotAuthorizeEveryPluginInAnOrigin() = setup(object {
        val history = DeliveryEvidence(DeliveryState.CLEARED, emptyMap())
    }) exercise {
        runCatching { PublishedDelivery.portal(setOf("uncleared"), history, fresh = false) }
    } verify { retry ->
        assertEquals("Clear only the individual plugin uncleared before retry.", retry.exceptionOrNull()?.message)
    }

    @Test
    fun portalReplaySkipsConfirmedPluginAndBlocksInterruptedOrUnknownAttempts() = setup(object {
        val history = DeliveryEvidence(
            DeliveryState.DEFERRED,
            mapOf("done" to DeliveryState.SUCCESS, "absent" to DeliveryState.CLEARED, "interrupted" to DeliveryState.PENDING),
        )
    }) exercise {
        val plan = PublishedDelivery.portal(setOf("done", "waiting", "absent"), history, fresh = false)
        val interrupted = runCatching { PublishedDelivery.portal(setOf("interrupted"), history, fresh = false) }
        val unknown = runCatching { PublishedDelivery.portal(setOf("waiting"), DeliveryEvidence(null, emptyMap()), fresh = false) }
        Triple(plan.due, interrupted.isFailure, unknown.isFailure)
    } verify { result ->
        assertEquals(Triple(setOf("waiting", "absent"), true, true), result)
    }
}
