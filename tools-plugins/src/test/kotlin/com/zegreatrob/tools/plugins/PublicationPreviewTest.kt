package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PublicationPreviewTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun movedPreviousTagStopsToolsPlanningDespiteSuccessfulStagedHistory() = setup(object {
        val fixture = PreviewFixture(directory, dashboardOrigin = "1.0.0")
        val previousCommit = "a".repeat(40)
        val moved = "b".repeat(40)
        val receipt = directory.resolve("build/planned/preview.sha256")
        val bin = directory.resolve("bin")
    }) {
        directory.resolve("settings.gradle.kts").appendText("\nincludeBuild(\"tools\")")
        directory.resolve("tools/settings.gradle.kts").writeText("rootProject.name = \"tools\"")
        directory.resolve("tools/build.gradle.kts").writeText("""tasks.register("generatePublicationFingerprints")""")
        directory.resolve("build.gradle.kts").writeText(
            """
            import com.zegreatrob.tools.plugins.archive
            import com.zegreatrob.tools.deliverer.DelivererExtension
            import com.zegreatrob.tools.deliverer.DelivererPlugin
            plugins { id("com.zegreatrob.tools.plugins.publication-versions") }
            tasks.register("prepareReleaseComparison")
            apply<DelivererPlugin>()
            extensions.getByType<DelivererExtension>().githubArchive(archive, "robertfmurdock/ze-great-tools", files("settings.gradle.kts"), files()) { candidate, _, _ -> candidate }
            """.trimIndent(),
        )
        bin.mkdirs()
        bin.resolve("gh").apply {
            writeText(
                """
                #!/bin/sh
                [ "$4" = "repos/robertfmurdock/ze-great-tools/git/ref/tags/1.0.0" ] || exit 1
                echo '{"object":{"type":"commit","sha":"$moved"}}'
                """.trimIndent(),
            )
            check(setExecutable(true))
        }
        val manifest = directory.resolve("tools/build/publication-fingerprints.tsv")
        val current = directory.resolve("current.tsv").copyTo(manifest).readText()
        fixture.runner().withArguments("prepareReleaseComparison", "-Pversion=1.0.0", "--no-configuration-cache").build()
        manifest.writeText(current.replace("1.0.0", "2.0.0"))
        receipt.parentFile.mkdirs()
        receipt.writeText("stale approval")
    } exercise {
        fixture.runner().withArguments("planPublication", "-Pversion=2.0.0", "--no-configuration-cache")
            .withEnvironment(
                System.getenv() - "PUBLICATION_ABSENCE" + mapOf(
                    "PREVIOUS_VERSION" to "1.0.0",
                    "PREVIOUS_COMMIT" to previousCommit,
                    "PREVIOUS_ASSETS" to directory.resolve("previous").absolutePath,
                    "PATH" to "$bin:${System.getenv("PATH")}",
                ),
            )
            .buildAndFail()
    } verify { failure ->
        assertContains(failure.output, "Tag 1.0.0 no longer points to $previousCommit")
        assertFalse(receipt.exists())
    }

    @Test
    fun diagnosticPreviewWithoutHistoryLeavesReleasePlanIntact() = setup(object {
        val fixture = PreviewFixture(directory)
        init {
            directory.resolve("previous/distribution.tsv").delete()
        }
        val approved = directory.resolve("build/publication-plan.tsv").apply {
            parentFile.mkdirs()
            writeText("approved release")
        }
    }) exercise {
        fixture.runner("--no-require-listing").build()
    } verify { preview ->
        assertTrue(preview.output.contains("retain com.zegreatrob.tools:other:0.9.0"))
        assertEquals("approved release", approved.readText())
    }

    @Test
    fun confirmedAbsenceAdvancesEveryDestinationWithReason() = setup(object {
        val fixture = PreviewFixture(directory)
        val previous = directory.resolve("previous")
        val listing = previous.resolve("release.json")
        val scenarios = mapOf(
            "unpublished" to { listing.writeText("[]") },
            "missing-manifest" to { listing.writeText("""[{"tag_name":"1.0.0","draft":false,"assets":[]}]""") },
        )
    }) exercise {
        scenarios.mapValues { (_, arrange) ->
            arrange()
            fixture.preview()
            fixture.plan.readLines().drop(1)
        }
    } verify { plans ->
        plans.forEach { (reason, rows) ->
            assertEquals(6, rows.size)
            assertTrue(rows.all { it.contains("\t2.0.0\tadvance\t") })
            assertTrue(rows.filter { it.startsWith("Central") }.all { it.endsWith("full: $reason") })
        }
    }

    @Test
    fun contradictoryVersionsCannotAuthorizeAnotherFullRelease() = setup(object {
        val fixture = PreviewFixture(directory)
        val versions = directory.resolve("previous/publication-versions.tsv")
        val original = versions.readText()
        val records = listOf(original.replace("1.0.0", "1.0.1"), original.replace("0.9.0", "3.0.0"))
    }) exercise {
        records.map { record ->
            versions.writeText(record)
            fixture.runner().buildAndFail().output to fixture.plan.exists()
        }
    } verify { failures ->
        failures.forEach { (output, planned) ->
            assertTrue(output.contains("Contradictory publication versions"))
            assertFalse(planned)
        }
    }

    @Test
    fun removedRuntimeStillReferencedByPluginBlocksSelectiveAndFullPlans() = setup(object {
        val fixture = PreviewFixture(directory)

        init {
            val current = directory.resolve("current.tsv")
            current.writeText(current.readLines().filterNot { it.contains("\t:runtime\t") }.joinToString("\n"))
        }
    }) exercise {
        listOf(fixture.runner(), fixture.runner("--absence=unpublished")).map {
            it.buildAndFail().output to fixture.plan.exists()
        }
    } verify { failures ->
        failures.forEach { (output, planExists) ->
            assertTrue(output.contains("Unresolved managed reference com.zegreatrob.tools:plugin -> com.zegreatrob.tools:runtime"))
            assertFalse(planExists)
        }
    }

    @Test
    fun failedReleaseLookupCannotAuthorizeFullRecovery() = setup(object {
        val fixture = PreviewFixture(directory)

        init {
            directory.resolve("previous/release.json").renameTo(directory.resolve("previous/release.part"))
        }
    }) exercise {
        fixture.runner().buildAndFail()
    } verify { failure ->
        assertTrue(failure.output.contains("Uncertain previous release: listing unavailable"))
        assertFalse(fixture.plan.exists())
    }

    @Test
    fun invalidCurrentDigestBlocksEvenFirstRelease() = setup(object {
        val fixture = PreviewFixture(directory)

        init {
            val current = directory.resolve("current.tsv")
            current.writeText(current.readText().replace("1.0.0", "2.0.0").replace("a".repeat(64), "invalid"))
        }
    }) exercise {
        fixture.runner("--absence=first-release").buildAndFail()
    } verify { failure ->
        assertTrue(failure.output.contains("Invalid current publication file"))
        assertFalse(fixture.plan.exists())
    }

    @Test
    fun interruptedTransferInvalidatesPreviousPlanUntilSuccessfulRetry() = setup(object {
        val fixture = PreviewFixture(directory)
        val record = directory.resolve("previous/publication-versions.tsv")
        val original = record.readText()

        init {
            fixture.preview()
            record.writeText(original.dropLast(5))
        }
    }) exercise {
        val failure = fixture.runner().buildAndFail()
        val stale = fixture.plan.exists()
        record.writeText(original)
        Triple(failure.output, stale, fixture.preview())
    } verify { (failure, stale, recovered) ->
        assertTrue(failure.contains("Incomplete transfer of publication-versions.tsv"))
        assertFalse(stale)
        assertTrue(recovered.contains("retain com.zegreatrob.tools:other:0.9.0"))
    }

    @Test
    fun unconfirmedRetentionBlocksPlanningWithoutRepublishingUnchangedModules() = setup(object {
        val fixture = PreviewFixture(directory)
        val previous = directory.resolve("previous")
        val record = previous.resolve("publication-versions.tsv")
        init {
            record.writeText(record.readText().replace("other\tretained\t0.9.0\t0.9.0", "other\tselected\t1.0.0\t1.0.0"))
            fixture.unchangedRuntime()
            fixture.history("failure")
        }
    }) exercise {
        fixture.runner().buildAndFail()
    } verify { failure ->
        assertTrue(failure.output.contains("Unconfirmed Central delivery of com.zegreatrob.tools:other:1.0.0"))
        assertFalse(fixture.plan.exists())
    }

    @Test
    fun conflictingDeliveryReportsCannotAuthorizeRetention() = setup(object {
        val fixture = PreviewFixture(directory)
        init {
            directory.resolve("previous/distribution.tsv").appendText("\n0.9.0\tCentral\tfailure\tcom.zegreatrob.tools:other")
        }
    }) exercise {
        fixture.runner().buildAndFail()
    } verify { failure ->
        assertTrue(failure.output.contains("Conflicting delivery history for com.zegreatrob.tools:other:0.9.0"))
        assertFalse(fixture.plan.exists())
    }

    @Test
    fun deferredOriginsRemainReusableWithoutRegistrySuccess() = setup(object {
        val fixture = PreviewFixture(directory)
        init {
            fixture.history("deferred")
            fixture.unchangedRuntime()
        }
    }) exercise {
        fixture.preview()
    } verify {
        val rows = fixture.plan.readLines().drop(1)
        assertEquals(6, rows.size)
        assertEquals("Portal\t${dashboard.name}\t2.0.0\tadvance\tindependent selection", rows.last())
        assertTrue(rows.dropLast(1).all { it.contains("\t0.9.0\tretain\t") })
    }

    @Test
    fun newRuntimeAdvancesDependentsAndExcludesRetiredModuleFromPayload() = setup(object {
        val fixture = PreviewFixture(directory, previousRuntime = "retired")
        val group = "com.zegreatrob.tools"
        val current = directory.resolve("current.tsv").readLines().drop(1).map { it.split('\t') }
        val full = current.sumOf { it[8].toLong() }
        val retained = current.single { it[4] == "other" }[8].toLong()
    }) exercise {
        fixture.preview()
    } verify { output ->
        val rows = fixture.plan.readLines()
        assertTrue(output.contains("Estimated Central bytes ${full - retained} of $full"))
        assertTrue("Central\t$group:retired\t0.9.0\tremove\tremoved from inventory" in rows)
        assertTrue("Central\t$group:other\t0.9.0\tretain\tunchanged" in rows)
        assertTrue(rows.any { it.startsWith("Central\t$group.demo:$group.demo.gradle.plugin\t2.0.0\tadvance\t$group:plugin -> $group:runtime -> new publication:") })
    }

    @Test
    fun runtimeChangeAdvancesPluginAndMarkerButRetainsUnrelatedVersion() = setup(object {
        val fixture = PreviewFixture(directory)
        val group = "com.zegreatrob.tools"
    }) exercise {
        fixture.preview()
    } verify { output ->
        assertEquals(
            listOf(
                "Central\t$group.demo:$group.demo.gradle.plugin\t2.0.0\tadvance\t$group:plugin -> $group:runtime -> changed jar",
                "Central\t$group:other\t0.9.0\tretain\tunchanged",
                "Central\t$group:plugin\t2.0.0\tadvance\t$group:runtime -> changed jar",
                "Central\t$group:runtime\t2.0.0\tadvance\tchanged jar",
            ),
            fixture.plan.readLines().filter { it.startsWith("Central\t") },
        )
        assertEquals("Portal\tcom.zegreatrob.tools.demo\t2.0.0\tadvance\tcom.zegreatrob.tools.demo:com.zegreatrob.tools.demo.gradle.plugin", fixture.plan.readLines().single { it.startsWith("Portal\t$group.demo\t") })
        assertTrue(output.contains("retain com.zegreatrob.tools:other:0.9.0"))
    }
}

private class PreviewFixture(val root: File, previousRuntime: String = "runtime", dashboardOrigin: String? = null) {
    val plan = root.resolve("build/diagnostic/publication-plan.tsv")
    private val group = "com.zegreatrob.tools"
    private val modules = mapOf("runtime" to null, "plugin" to "runtime", "$group.demo.gradle.plugin" to "plugin", "other" to null)

    private fun owner(name: String) = if (name.endsWith(".gradle.plugin")) "$group.demo" else group

    init {
        root.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"")
        root.resolve("build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.plugins.publication-versions") }
            tasks.previewPublication {
                manifest.set(layout.projectDirectory.file("current.tsv"))
                toolsDirectory.set(layout.projectDirectory.dir("tools"))
                assets.set(layout.projectDirectory.dir("previous"))
                requireListing.set(true)
            }
            """.trimIndent(),
        )
        val previous = root.resolve("previous").apply { mkdirs() }
        val rows = modules.map { (name, dependency) ->
            val pom = root.resolve("tools/$name/build/publications/main/pom-default.xml")
            pom.parentFile.mkdirs()
            val reference = dependency?.let {
                "<dependencies><dependency><groupId>$group</groupId><artifactId>$it</artifactId><version>1.0.0</version></dependency></dependencies>"
            }.orEmpty()
            pom.writeText("<project><groupId>${owner(name)}</groupId><artifactId>$name</artifactId><version>1.0.0</version>$reference</project>")
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(pom.readBytes()).toHexString()
            ":tools\t:$name\tmain\t${owner(name)}\t$name\t1.0.0\tpom\t\t${pom.length()}\t$hash\n"
        }
        val manifest = "publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n" + rows.joinToString("")
        val jar = ":tools\t:runtime\tmain\t$group\truntime\t1.0.0\tjar\t\t20\t"
        root.resolve("current.tsv").writeText(manifest + jar + "a".repeat(64) + "\n")
        previous.resolve("publication-fingerprints.tsv").writeText((manifest + jar + "b".repeat(64) + "\n").replace("runtime", previousRuntime))
        val previousModules = modules.keys.map { if (it == "runtime") previousRuntime else it }
        previous.resolve("publication-versions.tsv").writeText(
            "publication-versions-v1\t1.0.0\n" + previousModules.joinToString("") { "Central\t${owner(it)}:$it\tretained\t0.9.0\t0.9.0\n" } +
                "Portal\t$group.demo\tretained\t0.9.0\t0.9.0\n" +
                dashboardOrigin?.let { "Portal\t${dashboard.name}\tselected\t$it\t$it\n" }.orEmpty(),
        )
        val assets = previous.listFiles().orEmpty().joinToString(",") { """{"name":"${it.name}","size":${it.length()}}""" }
        previous.resolve("release.json").writeText("""[{"tag_name":"1.0.0","draft":false,"assets":[$assets]}]""")
        history("success")
    }

    fun unchangedRuntime() {
        root.resolve("previous/publication-fingerprints.tsv").copyTo(root.resolve("current.tsv"), overwrite = true)
    }

    fun history(state: String) {
        val records = root.resolve("previous/publication-versions.tsv").readLines().drop(1)
        root.resolve("previous/distribution.tsv").writeText(
            records.joinToString("\n") {
                val fields = it.split('\t')
                "${fields[4]}\t${fields[0]}\t$state\t${fields[1]}"
            },
        )
    }

    fun preview() = runner().build().output

    fun runner(vararg options: String) = GradleRunner.create().withProjectDir(root).withPluginClasspath()
        .withArguments("previewPublication", "-Pversion=1.0.0", "--candidate=2.0.0", "--configuration-cache", *options)
}
