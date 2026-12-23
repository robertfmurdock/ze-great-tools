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

internal data class Manifest(val version: String, val target: String, val publications: Map<Coordinate, Publication>)
internal data class Coordinate(val group: String, val artifact: String) {
    override fun toString() = "$group:$artifact"
}

internal data class Role(val extension: String, val classifier: String) {
    override fun toString() = if (classifier.isEmpty()) extension else "$extension:$classifier"
}

internal data class Publication(val version: String, val files: Map<Role, Evidence>, val owner: PublicationOwner)
internal data class Evidence(val bytes: Long, val digest: String)
internal data class Entry(val owner: PublicationOwner, val coordinate: Coordinate, val version: String, val role: Role, val evidence: Evidence)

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

internal fun parseManifest(lines: List<String>, side: String): Manifest {
    val header = lines.firstOrNull()?.split('\t').orEmpty()
    require(header.size == 4 && header.none { it.isBlank() || invalidEscape.containsMatchIn(it) }) { "invalid $side header" }
    require(header.first() == "publication-fingerprints-v1") { "unsupported $side format" }
    require(header.last() == "complete") { "incomplete $side" }
    val entries = lines.drop(1).mapIndexed { index, line -> parseEntry(line, side, index + 2) }
    return Manifest(
        header[1],
        header[2],
        entries.groupBy { it.coordinate }.mapValues { (key, rows) ->
            rows.publication(side, key)
        },
    )
}

private val invalidEscape = Regex("%(?!25|09|0D|0A)")
private val digestPattern = Regex("[0-9a-f]{64}")

internal fun parseEntry(line: String, side: String, number: Int): Entry {
    val fields = line.split('\t')
    val size = fields.getOrNull(8)?.toLongOrNull()
    require(
        fields.size == 10 && fields.take(7).none { it.isBlank() } && fields.none { invalidEscape.containsMatchIn(it) } &&
            size != null && size >= 0 && size.toString() == fields[8] && digestPattern.matches(fields[9]),
    ) { "invalid $side row $number" }
    return Entry(PublicationOwner(fields[0], fields[1], fields[2]), Coordinate(fields[3], fields[4]), fields[5], Role(fields[6], fields[7]), Evidence(size, fields[9]))
}

private fun List<Entry>.publication(side: String, key: Coordinate): Publication {
    val first = first()
    require(all { it.owner == first.owner && it.version == first.version }) { "ambiguous $side coordinate $key" }
    val files = associate { it.role to it.evidence }
    require(files.size == size) { "duplicate $side role for $key" }
    require(Role("pom", "") in files) { "missing $side POM for $key" }
    return Publication(first.version, files, first.owner)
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

private fun Manifest.requireCompatible(expectedVersion: String, expectedTarget: String) {
    require(expectedVersion == version) { "build version mismatch ($expectedVersion vs $version)" }
    require(expectedTarget == target) { "target mismatch ($expectedTarget vs $target)" }
}

internal fun compareManifests(before: Manifest, after: Manifest): List<Finding> {
    after.requireCompatible(before.version, before.target)
    return (before.publications.keys + after.publications.keys).sortedWith(compareBy(Coordinate::group, Coordinate::artifact)).map { key ->
        compareFiles(key, before.publications[key], after.publications[key])
    }
}

private fun compareFiles(key: Coordinate, before: Publication?, after: Publication?): Finding {
    require(before == null || after == null || before.version == after.version) {
        "publication version mismatch for $key (${before?.version} vs ${after?.version})"
    }
    val old = before?.files.orEmpty()
    val new = after?.files.orEmpty()
    val differences = (old.keys + new.keys).sortedWith(compareBy(Role::extension, Role::classifier))
        .associateWith { change(old[it], new[it]) }.filterValues { it != "unchanged" }
    return Finding(key, (before ?: checkNotNull(after)).version, change(before?.files, after?.files), differences)
}

private fun <T> change(before: T?, after: T?) = when {
    before == null -> "added"
    after == null -> "removed"
    before == after -> "unchanged"
    else -> "changed"
}

internal data class Finding(val key: Coordinate, val version: String, val status: String, val differences: Map<Role, String>) {
    fun summary() = "$key:$version $status" + differences.entries.joinToString("") { (role, action) -> " | $action $role" }

    fun tsv(): String {
        val prefix = "${key.group}\t${key.artifact}\t$version\t$status"
        if (differences.isEmpty()) return "$prefix\n"
        return differences.entries.joinToString("") { (role, action) ->
            "$prefix\t${role.extension}\t${role.classifier}\t$action\n"
        }
    }
}
