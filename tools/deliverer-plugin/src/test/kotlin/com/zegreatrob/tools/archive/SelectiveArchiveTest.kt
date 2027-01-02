package com.zegreatrob.tools.archive

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.Assignment
import com.zegreatrob.tools.Coordinate
import com.zegreatrob.tools.PublicationAction
import com.zegreatrob.tools.PublicationOwner
import com.zegreatrob.tools.StagedCandidate
import com.zegreatrob.tools.StagingPlan
import com.zegreatrob.tools.readReleaseRecord
import com.zegreatrob.tools.writeDecisions
import com.zegreatrob.tools.writeReleaseRecord
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class SelectiveArchiveTest {
    @TempDir lateinit var root: File
    private val library = "example/lib/1.0.0/lib-1.0.0.pom"
    private val plugin = "example/plugin/2.0.0/plugin-2.0.0.pom"

    @Test
    fun parentCoordinatesCannotStandInForTheAssignedPublication() = setup(object {
        val parent = pom("lib", "1.0.0").replace("project", "parent")
        val archive = root.historicalArchive(libraryPom = pom("wrong", "1.0.0").replace("<project>", "<project>$parent"))
        val destination = root.resolve("fresh")
    }) exercise {
        runCatching { recoverSelectiveArchive(archive, "3.0.0", archive.digest(), destination) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Wrong POM for example:lib:1.0.0")
        destination.exists().assertIsEqualTo(false)
    }

    @Test
    fun nextReleaseKeepsThePreArchiveOriginAndBothSignatureSets() = setup(object {
        val previous = root.historicalArchive("2.0.0")
        val prior = recoverSelectiveArchive(previous, "2.0.0", previous.digest(), root.resolve("prior"))
        val stage = root.resolve("stage").apply { mkdirs() }
        val output = root.resolve("approved.zip")
        val fresh = root.resolve("fresh")
    }) {
        stage.historicalArchive()
        stage.resolve("plan.tsv").writeDecisions(stage.resolve("release.record").readReleaseRecord().assignments)
    } exercise {
        val approval = prior.writeSelectiveArchive(stage, root.resolve("prior/repository"), output)
        root.resolve("prior").deleteRecursively()
        previous.delete()
        recoverSelectiveArchive(output, "3.0.0", approval, fresh).requiredPublications(fresh.resolve("repository"))
    } verify { modules ->
        modules.associate { it.name to it.origin }.assertIsEqualTo(mapOf("example:lib" to "1.0.0", "example:plugin" to "2.0.0"))
        modules.flatMap { it.files.keys }.toSet().assertIsEqualTo(setOf(library, "$library.asc", plugin, "$plugin.asc"))
        modules.single { it.origin == "1.0.0" }.archive.deployed.assertIsEqualTo(setOf("example:lib", "example:plugin"))
    }

    @Test
    fun authenticatedMixedRecordCannotStandInForUniformBootstrap() = setup(object {
        val record = root.resolve("release.record")
    }) {
        root.historicalArchive()
    } exercise {
        runCatching { bootstrapSelectiveArchive(record, record.digest()) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Expected an approved uniform release capture")
    }

    @Test
    fun approvedUniformCaptureCanBootstrapTheFirstSignedStage() = setup(FirstStage()) exercise {
        val approval = prior.writeSelectiveArchive(stage, repository, output)
        recoverSelectiveArchive(output, "2.0.0", approval, root.resolve("fresh"))
    } verify { verified ->
        verified.digests.assertIsEqualTo(mapOf(library to repository.resolve(library).digest(), plugin to repository.resolve(plugin).digest()))
    }

    @Test
    fun replacingTheSignedCandidateAfterStagingCannotProduceAnArchive() = setup(FirstStage()) {
        repository.resolve("$plugin.asc").writeText("unexpected signature")
    } exercise {
        runCatching { prior.writeSelectiveArchive(stage, repository, output) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Candidate evidence mismatch for example:plugin:2.0.0")
        output.exists().assertIsEqualTo(false)
    }

    private inner class FirstStage {
        val stage = root.resolve("stage").apply { mkdirs() }
        val repository = root.resolve("repository")
        val output = root.resolve("output.zip")
        val prior: SelectiveArchive

        init {
            stage.historicalArchive("2.0.0")
            val record = stage.resolve("release.record").readReleaseRecord()
            stage.resolve("plan.tsv").writeDecisions(record.assignments)
            repository.resolve(library).apply {
                parentFile.mkdirs()
                writeText(pom("lib", "1.0.0"))
            }
            repository.resolve("$library.asc").writeText("library signature")
            val uniform = root.resolve("uniform.record")
            val inputs = record.inventories.keys.associateWith { name ->
                val file = stage.resolve("$name.tsv")
                val hash = repository.resolve(library).digest()
                root.resolve(file.name).apply { writeText(file.readText().replace("a".repeat(64), hash)) }
            }
            uniform.writeReleaseRecord(
                "1.0.0",
                record.assignments.mapValues { (_, assignment) ->
                    assignment.copy(version = "1.0.0", action = PublicationAction.RETAIN, reason = "uniform release")
                },
                inputs,
            )
            prior = bootstrapSelectiveArchive(uniform, uniform.digest())
            val scratch = repository.resolve(".selective-${java.util.UUID.randomUUID()}")
            val candidate = StagedCandidate(StagingPlan(stage), Coordinate("example", "plugin"), "2.0.0", repository, scratch)
            candidate.needsUpload(emptySet())
            scratch.resolve(plugin).apply {
                parentFile.mkdirs()
                writeText(pom("plugin", "2.0.0"))
            }
            scratch.resolve("$plugin.asc").writeText("plugin signature")
            candidate.complete(emptySet())
        }
    }

    @Test
    fun allRetainedReleaseRecoversBothProducerOriginsWithoutOlderArchives() = setup(object {
        val archive = root.historicalArchive()
        val approval = archive.digest()
        val destination = root.resolve("fresh")
    }) exercise {
        recoverSelectiveArchive(archive, "3.0.0", approval, destination)
    } verify {
        destination.resolve("release.record").readText().assertIsEqualTo(root.resolve("release.record").readText())
        val repository = destination.resolve("repository")
        repository.walk().filter { it.isFile }.associate { it.relativeTo(repository).path to it.readText() }.assertIsEqualTo(
            mapOf(
                library to pom("lib", "1.0.0"),
                "$library.asc" to "signature for $library",
                plugin to pom("plugin", "2.0.0"),
                "$plugin.asc" to "signature for $plugin",
            ),
        )
    }

    @Test
    fun signedBytesChangedAfterApprovalNeverReachTheRecoveryDirectory() = setup(object {
        val archive = root.historicalArchive()
        val approval = archive.digest()
        val destination = root.resolve("fresh")
    }) {
        archive.replaceEntry("repository/$plugin.asc", "changed signature").copyTo(archive, overwrite = true)
    } exercise {
        runCatching { recoverSelectiveArchive(archive, "3.0.0", approval, destination) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Archive does not match approval for 3.0.0")
        destination.exists().assertIsEqualTo(false)
    }

    @Test
    fun missingRetainedOriginInAnApprovedArchiveCannotTriggerBootstrap() = setup(object {
        val archive = root.historicalArchive().replaceEntry("origins.tsv", "1.0.0\texample:plugin\n2.0.0\texample:plugin\n")
        val destination = root.resolve("fresh")
    }) exercise {
        runCatching { recoverSelectiveArchive(archive, "3.0.0", archive.digest(), destination) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Wrong origin for example:lib:1.0.0")
        destination.exists().assertIsEqualTo(false)
    }

    @Test
    fun markerWithoutAnImplementationCannotEnterRecovery() = setup(object {
        val archive = markerWithoutImplementation()
        val destination = root.resolve("fresh")
    }) exercise {
        runCatching { recoverSelectiveArchive(archive, "2.0.0", archive.digest(), destination) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Invalid marker target for example:example.gradle.plugin")
        destination.exists().assertIsEqualTo(false)
    }

    private fun markerWithoutImplementation(): File {
        val id = Coordinate("example", "example.gradle.plugin")
        val file = "example/example.gradle.plugin/2.0.0/example.gradle.plugin-2.0.0.pom"
        val pom = root.resolve("pom").apply { writeText(pom(id.artifact, "2.0.0")) }
        val inventory = root.resolve("plugins.tsv").apply {
            writeText(
                "publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n" +
                    ":plugins\t:plugin\tmarker\texample\texample.gradle.plugin\t1.0.0\tpom\t\t1\t${"a".repeat(64)}\n",
            )
        }
        val record = root.resolve("release.record")
        val assignment = Assignment(PublicationOwner(":plugins", ":plugin", "marker"), "2.0.0", PublicationAction.ADVANCE, "changed")
        record.writeReleaseRecord("2.0.0", mapOf(id to assignment), mapOf("plugins" to inventory))
        return root.resolve("marker.zip").apply {
            ZipOutputStream(outputStream()).use { zip ->
                zip.text("release.record", record.readText())
                zip.text("origins.tsv", "2.0.0\t$id\n")
                zip.text("files.tsv", "2.0.0\t$id\t$file\n")
                zip.text("staged.sha256", "${record.digest()}  release.record\n${pom.digest()}  $file\n")
                zip.text("repository/$file", pom.readText())
                zip.text("repository/$file.asc", "signature")
            }
        }
    }

    private fun File.replaceEntry(path: String, replacement: String): File {
        val target = root.resolve("edited.zip")
        ZipFile(this).use { source ->
            ZipOutputStream(target.outputStream()).use { zip ->
                source.entries().asSequence().forEach { item ->
                    zip.text(item.name, if (item.name == path) replacement else source.getInputStream(item).bufferedReader().use { it.readText() })
                }
            }
        }
        return target
    }

    private fun pom(artifact: String, version: String) = "<project><groupId>example</groupId><artifactId>$artifact</artifactId><version>$version</version></project>"
}
