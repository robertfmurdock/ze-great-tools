package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.row
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.IOException
import java.nio.file.Files

@DisableCachingByDefault(because = "Prints the comparison on every invocation")
abstract class ComparePublicationFingerprintsTask : DefaultTask() {
    @get:Option(option = "baseline", description = "Previous publication manifest")
    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val baseline: RegularFileProperty

    @get:Option(option = "candidate", description = "New publication manifest")
    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val candidate: RegularFileProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun compare() {
        val output = report.get().asFile
        val results = try {
            compareManifests(baseline.readManifest("baseline"), candidate.readManifest("candidate"))
        } catch (failure: IllegalArgumentException) {
            output.writeText("publication-comparison-v1\tunavailable\t${failure.message}\n")
            logger.quiet("Publication comparison unavailable: ${failure.message}")
            return
        }
        output.writeText("publication-comparison-v1\tcomplete\n" + results.joinToString("") { it.tsv() })
        logger.quiet(results.summary())
    }
}

internal fun comparePublications(previous: List<String>, current: List<String>): String = compareManifests(parseManifest(previous, "baseline"), parseManifest(current, "candidate")).summary()

private fun List<Finding>.summary() = joinToString("\n") { it.summary() }.ifEmpty { "No publications" }

private fun RegularFileProperty.readManifest(side: String): Manifest {
    val file = orNull?.asFile
    require(file != null && file.isFile) { "missing $side" }
    val lines = try {
        Files.readAllLines(file.toPath())
    } catch (exception: IOException) {
        throw IllegalArgumentException("unreadable $side", exception)
    }
    return parseManifest(lines, side)
}

internal fun RegularFileProperty.publicationContribution(version: String, target: String): String = readManifest("current").publicationContribution(version, target)

internal fun Manifest.publicationContribution(expectedVersion: String, expectedTarget: String): String {
    requireCompatible(row(expectedVersion), row(expectedTarget))
    val files = publications.flatMap { (coordinate, publication) ->
        publication.files.map { (role, evidence) ->
            listOf(
                coordinate.group,
                coordinate.artifact,
                publication.version,
                role.extension,
                role.classifier,
                evidence.bytes,
                evidence.digest,
            ).joinToString("\t")
        }
    }
    return files.sorted().joinToString("\n", prefix = "publication-fingerprints-v1\t$version\t$target\n")
}
