package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class DashboardPublicationTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun extraMarkerDependenciesAndTestOnlyImplementationsCannotAuthorizeReuse() = setup(object {
        val id = dashboard.name
        val implementation = "<groupId>com.zegreatrob.tools</groupId><artifactId>dashboard-test-summary</artifactId><version>1.0.0</version>"
        val extra = "<dependency><groupId>other</groupId><artifactId>extra</artifactId><version>1</version></dependency>"
        val markers = listOf(
            "<dependency>$implementation</dependency>",
            "<dependency>$implementation</dependency>$extra",
            "<dependency>$implementation<scope>test</scope></dependency>",
        ).mapIndexed { index, dependencies ->
            directory.resolve("$index.xml").apply {
                writeText(
                    "<project><groupId>$id</groupId><artifactId>$id.gradle.plugin</artifactId>" +
                        "<version>1.0.0</version><dependencies>$dependencies</dependencies></project>",
                )
            }
        }
    }) exercise {
        markers.map { runCatching { verifyDashboardMarker(it, "1.0.0") }.isSuccess }
    } verify { allowed ->
        assertEquals(listOf(true, false, false), allowed)
    }

    @Test
    fun onlySuccessfulDeliveryWithMatchingPublicFilesAllowsReuse() = setup(object {
        val archived = DashboardPayload("binary", "listing", "pom", "metadata")
        val cases = listOf(
            "success" to archived,
            "pending" to archived,
            "failure" to archived,
            "success" to archived.copy(pom = "conflict"),
            "success" to null,
        )
    }) exercise {
        cases.map { (state, public) ->
            runCatching {
                val response = """[[{"context":"distribution/1.0.0/Dashboard","state":"$state"}]]"""
                verifyDashboardDelivery("1.0.0", archived, deliveryHistory("1.0.0", response)) {
                    public ?: error("missing marker")
                }
            }.isSuccess
        }
    } verify { allowed ->
        assertEquals(listOf(true, false, false, false, false), allowed)
    }

    @Test
    fun consecutiveSkipsVerifyTheOriginalSelectionUntilBinaryOrMetadataChanges() = setup(object {
        val payload = DashboardPayload("jar", "listing", "dependencies", "variants")
        val changed = payload.copy(jar = "changed")
        val origins = mutableListOf<String>()
    }) exercise {
        var previous: PublicationVersions? = null
        listOf(payload, payload, payload, changed, changed.copy(variants = "new JVM")).mapIndexed { index, candidate ->
            val next = "1.0.$index"
            val chosen = dashboardChoice(next, previous, candidate) { origin ->
                origins.add(origin)
                if (origin == "1.0.3") changed else payload
            }
            previous = PublicationVersions(next, mapOf(dashboard to Version(chosen, chosen)))
            chosen
        }
    } verify { choices ->
        assertEquals(listOf("1.0.0", "1.0.0", "1.0.0", "1.0.3", "1.0.4"), choices)
        assertEquals(listOf("1.0.0", "1.0.0", "1.0.0", "1.0.3"), origins)
    }
}
