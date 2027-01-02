package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PortalDeliveryTest {
    @TempDir
    lateinit var journal: File

    @Test
    fun `advancing Logs selects both its IDs together and leaves Action alone`() = setup(object {
        val plan = project("logs", PublicationAction.ADVANCE, "sample.logs", "sample.console") +
            project("action", PublicationAction.RETAIN, "sample.action")
    }) exercise {
        plan.selectedPortalProjects()
    } verify { selected ->
        selected.map { it.project to it.ids }.assertIsEqualTo(listOf(":logs" to listOf("sample.console", "sample.logs")))
    }

    @Test
    fun `advancing only Minspy selects no Portal project`() = setup(object {
        val plan = project("logs", PublicationAction.RETAIN, "sample.logs") +
            project("action", PublicationAction.RETAIN, "sample.action") +
            (Coordinate("sample", "minspy") to Assignment(PublicationOwner(":libraries", ":minspy", "main"), "2", PublicationAction.ADVANCE, "changed"))
    }) exercise {
        plan.selectedPortalProjects()
    } verify { selected ->
        selected.assertIsEqualTo(emptyList())
    }

    private fun project(name: String, action: PublicationAction, vararg ids: String) = buildMap {
        fun assignment(publication: String) = Assignment(PublicationOwner(":plugins", ":$name", publication), if (action == PublicationAction.ADVANCE) "2" else "1", action, "example")
        put(Coordinate("sample", name), assignment("pluginMaven"))
        ids.forEach { put(Coordinate(it, "$it.gradle.plugin"), assignment("${it}PluginMarkerMaven")) }
    }

    private fun requestPublication(visibleFile: String? = null) = restart().begin { visibleFile }

    private fun restart() = PortalAttempt(journal, "publisher :plugins :action 2 sample.action")

    @Test
    fun `pending submission cannot be retried just because nothing is visible`() = setup(object {}) exercise {
        val submitted = requestPublication()
        val retried = requestPublication()
        submitted to retried
    } verify { (submitted, retried) ->
        submitted.assertIsEqualTo(true)
        retried.assertIsEqualTo(false)
    }

    @Test
    fun `a confirmed rejection permits one retry and cannot be reused for its replacement`() = setup(object {}) exercise {
        requestPublication()
        confirmNonpublication()
        val retry = requestPublication()
        val replay = requestPublication()
        retry to replay
    } verify { (retry, replay) ->
        retry.assertIsEqualTo(true)
        replay.assertIsEqualTo(false)
    }

    @Test
    fun `acceptance blocks resubmission even with contradictory owner confirmation and 404 reads`() = setup(object {}) exercise {
        val submission = restart()
        submission.begin { null }
        submission.accepted()
        confirmNonpublication()
        requestPublication()
    } verify { retry ->
        retry.assertIsEqualTo(false)
    }

    @Test
    fun `a partial group blocks retries even after the visible file disappears`() = setup(object {}) exercise {
        requestPublication()
        confirmNonpublication()
        val partial = requestPublication(visibleFile = "action-2.jar")
        val absent = requestPublication()
        partial to absent
    } verify { (partial, absent) ->
        partial.assertIsEqualTo(false)
        absent.assertIsEqualTo(false)
    }

    private fun confirmNonpublication() {
        journal.resolve("intent").copyTo(journal.resolve("rejected-unpublished"))
    }
}
