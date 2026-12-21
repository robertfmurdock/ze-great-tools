package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PublicationVersionsTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun nextReleaseRetainsBomAdvancesPluginAndOmitsRetiredModule() = setup(object {
        val bom = Publication(Channel.Central, "com.zegreatrob.tools:tools-bom")
        val plugin = Publication(Channel.Portal, "com.example.plugin")
        val retired = Publication(Channel.Central, "example:old")
    }) exercise {
        val first = PublicationVersions("1.0.0", listOf(bom, plugin, retired).associateWith { Version("1.0.0", "1.0.0") })
        PublicationVersions("1.1.0", mapOf(bom to readVersions("1.0.0", first.record())?.entries?.get(bom), plugin to Version("1.1.0", "1.1.0")))
    } verify { next ->
        assertEquals(
            "publication-versions-v1\t1.1.0\n" +
                "Central\tcom.zegreatrob.tools:tools-bom\tretained\t1.0.0\t1.0.0\n" +
                "Portal\tcom.example.plugin\tselected\t1.1.0\t1.1.0\n",
            next.record(),
        )
        assertEquals(
            listOf(
                "implementation(platform(\"com.zegreatrob.tools:tools-bom:1.0.0\"))",
                "id(\"com.example.plugin\") version \"1.1.0\"",
            ),
            next.summary().lines().filter { it.startsWith("implementation") || it.startsWith("id(") },
        )
    }

    @Test
    fun releasePagePreservesCliNotesAndLinksTheRecordedDashboardRequest() = setup(object {
        val cli = "# CLI downloads\n\nnpm install -g example@1.0.0\n"
        val origin = Version("1.0.0", "1.0.0")
        val releases = listOf("1.0.0", "2.0.0", "3.0.0").map { PublicationVersions(it, mapOf(dashboard to origin)) }
    }) exercise {
        releases.map { release ->
            val record = requireNotNull(readVersions(release.release, release.record()))
            record.releaseNotes(cli) to release.summary()
        }
    } verify { pages ->
        pages.zip(listOf("selected", "retained", "retained")).forEach { (rendered, action) ->
            val (page, summary) = rendered
            assertTrue(page.startsWith(cli))
            assertContains(page, summary.lines().single { it.startsWith("id(") })
            assertContains(page, "[Dashboard 1.0.0](https://plugins.gradle.org/plugin/${dashboard.name}/1.0.0) ($action)")
            assertContains(page, "[tag 1.0.0](https://github.com/$REPO/releases/tag/1.0.0)")
            assertContains(page, "id(\"${dashboard.name}\") version \"1.0.0\"")
        }
        assertContains(pages.first().first, "Availability is unconfirmed")
    }

    @Test
    fun plannedReleaseRetainsDashboardPluginAndMarkerWhileAdvancingCore() = setup(object {
        val preview = directory.resolve("preview.tsv").apply {
            writeText("publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n")
            for ((module, name) in listOf("plugin" to "example:plugin", "plugin" to "demo:demo.gradle.plugin", "core" to "example:core")) {
                appendText(":tools\t:$module\tmain\t${name.replace(':', '\t')}\t1.0.0\tpom\t\t42\t${"a".repeat(64)}\n")
            }
        }
        init {
            directory.resolve("plan.tsv").writeText(
                "publication-plan-v1\t2.0.0\t1.0.0\t${preview.digest()}\tevidence\tselective\t42\t126\n" +
                    "Central\texample:plugin\t0.9.0\tretain\tunchanged\n" +
                    "Central\tdemo:demo.gradle.plugin\t0.9.0\tretain\tunchanged\n" +
                    "Portal\t${dashboard.name}\t0.9.0\tretain\tunchanged\n" +
                    "Portal\tdemo\t0.9.0\tretain\tmarker\n" +
                    "Central\texample:core\t2.0.0\tadvance\tchanged\n",
            )
            directory.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"")
            directory.resolve("build.gradle.kts").writeText(
                """
                plugins { id("com.zegreatrob.tools.plugins.publication-versions") }
                tasks.generatePublicationVersions {
                    manifest.set(layout.projectDirectory.file("preview.tsv"))
                    plan.set(layout.projectDirectory.file("plan.tsv"))
                }
                """.trimIndent(),
            )
        }
    }) exercise {
        GradleRunner.create().withProjectDir(directory).withPluginClasspath()
            .withArguments("generatePublicationVersions", "-Pversion=2.0.0", "--configuration-cache").build()
    } verify {
        assertEquals(
            "publication-versions-v1\t2.0.0\n" +
                "Central\tdemo:demo.gradle.plugin\tretained\t0.9.0\t0.9.0\n" +
                "Central\texample:core\tselected\t2.0.0\t2.0.0\n" +
                "Central\texample:plugin\tretained\t0.9.0\t0.9.0\n" +
                "Portal\tcom.zegreatrob.tools.dashboard-test-summary\tretained\t0.9.0\t0.9.0\n" +
                "Portal\tdemo\tretained\t0.9.0\t0.9.0\n",
            directory.resolve("build/publication-versions.tsv").readText(),
        )
    }
}
