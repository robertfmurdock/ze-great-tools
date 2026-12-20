package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class PublicationVersionsTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun nextReleaseRetainsBomAdvancesPluginAndOmitsRetiredModule() = setup(object {
        val bom = Publication(Channel.Central, "com.zegreatrob.tools:tools-bom")
        val plugin = Publication(Channel.Portal, "com.example.plugin")
        val retired = Publication(Channel.Central, "example:old")
    }) exercise {
        val first = publicationVersions("1.0.0", setOf(bom, plugin, retired), null) { true }
        publicationVersions("1.1.0", setOf(bom, plugin), readVersions("1.0.0", first.record())) { it == plugin }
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
    fun unavailableBaselineLeavesSkippedBomUnknown() = setup(object {
        val bom = Publication(Channel.Central, "com.zegreatrob.tools:tools-bom")
        val header = "publication-versions-v1\t1.0.0\n"
        val row = "Central\tcom.zegreatrob.tools:tools-bom\tselected\t1.0.0\t1.0.0\n"
        val inputs = listOf("unreadable", header + row.dropLast(2), header.replace("1.0.0", "0.9.0") + row)
    }) exercise {
        inputs.map { publicationVersions("1.1.0", setOf(bom), readVersions("1.0.0", it)) { false }.record() }
    } verify { records ->
        assertEquals(
            List(inputs.size) { "publication-versions-v1\t1.1.0\nCentral\tcom.zegreatrob.tools:tools-bom\tunknown\t\t\n" },
            records,
        )
    }

    @Test
    fun pausedBuildReusesCentralAndToolsPluginVersionsButAdvancesDashboard() = setup(object {
        val output = directory.resolve("build/publication-versions.tsv")
        val prior = directory.resolve("previous/publication-versions.tsv")
        init {
            directory.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"")
            directory.resolve("build.gradle.kts").writeText(
                """
                plugins { id("com.zegreatrob.tools.plugins.publication-versions") }

                tasks.generatePublicationVersions {
                    manifest.set(layout.projectDirectory.file("manifest.tsv"))
                    toolsPaused.set(version.toString() == "1.1.0")
                    previousRelease.set("1.0.0")
                    previousRecord.set(layout.projectDirectory.file("previous/publication-versions.tsv"))
                }
                """.trimIndent(),
            )
        }

        fun generate(version: String) {
            directory.resolve("manifest.tsv").writeText(
                "publication-fingerprints-v1\t$version\tdefault\tcomplete\n" +
                    ":tools\t:example\texamplePluginMarkerMaven\texample\texample.gradle.plugin\t$version\tpom\t\t1\tdigest\n",
            )
            GradleRunner.create().withProjectDir(directory).withPluginClasspath()
                .withArguments("generatePublicationVersions", "-Pversion=$version", "--configuration-cache")
                .build()
        }
    }) exercise {
        generate("1.0.0")
        output.copyTo(prior)
        generate("1.1.0")
    } verify {
        assertEquals(
            "publication-versions-v1\t1.1.0\n" +
                "Central\texample:example.gradle.plugin\tretained\t1.0.0\t1.0.0\n" +
                "Portal\tcom.zegreatrob.tools.dashboard-test-summary\tselected\t1.1.0\t1.1.0\n" +
                "Portal\texample\tretained\t1.0.0\t1.0.0\n",
            output.readText(),
        )
    }

    @Test
    fun plannedReleaseRetainsPluginAndMarkerWhileAdvancingCoreAndDashboard() = setup(object {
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
                    "Portal\tdemo\t0.9.0\tretain\tmarker\n" +
                    "Central\texample:core\t2.0.0\tadvance\tchanged\n",
            )
            directory.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"")
            directory.resolve("build.gradle.kts").writeText(
                """
                plugins { id("com.zegreatrob.tools.plugins.publication-versions") }
                tasks.generatePublicationVersions {
                    toolsPaused.set(false)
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
                "Portal\tcom.zegreatrob.tools.dashboard-test-summary\tselected\t2.0.0\t2.0.0\n" +
                "Portal\tdemo\tretained\t0.9.0\t0.9.0\n",
            directory.resolve("build/publication-versions.tsv").readText(),
        )
    }
}
