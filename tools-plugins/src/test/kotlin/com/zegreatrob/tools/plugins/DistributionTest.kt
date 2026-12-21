package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import kotlin.test.Test
import kotlin.test.assertEquals

class DistributionTest {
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
        Destination.entries.associateWith(versions::assetsFor)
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
    fun portalReplaySkipsConfirmedPluginAndBlocksInterruptedOrUnknownAttempts() = setup(object {
        val history = DeliveryHistory(mapOf("Portal" to "deferred", "Portal/done" to "success", "Portal/absent" to "cleared", "Portal/interrupted" to "pending"))
    }) exercise {
        val due = portalDue(setOf("done", "waiting", "absent"), history, fresh = false)
        val interrupted = runCatching { portalDue(setOf("interrupted"), history, fresh = false) }
        val unknown = runCatching { portalDue(setOf("waiting"), DeliveryHistory(emptyMap()), fresh = false) }
        Triple(due, interrupted.isFailure, unknown.isFailure)
    } verify { result ->
        assertEquals(Triple(setOf("waiting", "absent"), true, true), result)
    }
}
