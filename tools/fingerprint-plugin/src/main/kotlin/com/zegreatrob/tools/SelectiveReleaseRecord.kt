package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.toHex
import java.io.File
import java.security.MessageDigest

private const val FORMAT = "selective-release-v1"

/** Version used to generate comparison inputs, independent of the assigned Maven versions. */
fun File.selectiveComparisonVersion(build: String): String = readReleaseRecord().inventories.getValue(build).version

internal data class ReleaseRecord(
    val candidate: String,
    val assignments: Map<Coordinate, Assignment>,
    val inventories: Map<String, Manifest>,
) {
    init {
        val owners = buildMap {
            inventories.forEach { (name, manifest) ->
                require(manifest.publications.isNotEmpty()) { "Empty inventory for $name" }
                manifest.publications.forEach { (id, publication) ->
                    require(publication.owner.build == ":$name" && id !in this) { "Unexpected inventory for $id" }
                    put(id, publication.owner)
                }
            }
        }
        require(assignments.mapValues { it.value.owner } == owners) { "Release assignments differ from inventories" }
        require(assignments.values.all { it.action != PublicationAction.ADVANCE || it.version == candidate }) { "Release candidate mismatch" }
    }
}

internal fun ReleaseRecord.sharedComparisonVersion(): String {
    val versions = inventories.mapValues { it.value.version }
    val version = requireNotNull(versions.values.distinct().singleOrNull()) {
        "Cannot export one comparison version for $versions. Configure each build explicitly."
    }
    require(version.matches(Regex("[A-Za-z0-9][A-Za-z0-9._+-]*"))) { "Invalid comparison version" }
    return version
}

private fun String.checksum() = MessageDigest.getInstance("SHA-256").digest(toByteArray()).toHex()

internal fun File.writeReleaseRecord(candidate: String, assignments: Map<Coordinate, Assignment>, inputs: Map<String, File>) {
    val payload = buildString {
        appendLine(candidate)
        append(assignments.decisionText())
        inputs.toSortedMap().forEach { (name, file) ->
            appendLine()
            appendLine(name)
            appendLine(file.readLines().joinToString("\n"))
        }
    }
    payload.parseRecord()
    writeText("$FORMAT\t${payload.checksum()}\n$payload")
}

internal fun File.readReleaseRecord() = readText().parseReleaseRecord()

internal fun String.parseReleaseRecord(): ReleaseRecord {
    val text = this
    val header = text.substringBefore('\n').split('\t')
    require(header.size == 2 && header.first() == FORMAT) { "Unsupported selective release record" }
    val payload = text.substringAfter('\n')
    require(payload.checksum() == header.last()) { "Selective release record checksum mismatch" }
    return payload.parseRecord()
}

private fun String.parseRecord(): ReleaseRecord {
    val sections = removeSuffix("\n").split("\n\n")
    val plan = sections.first().lines()
    val inventories = buildMap {
        sections.drop(1).forEach { section ->
            val name = section.substringBefore('\n')
            require(name !in this) { "Duplicate inventory for $name" }
            put(name, parseManifest(section.lines().drop(1), "previous $name"))
        }
    }
    return ReleaseRecord(plan.first(), plan.drop(1).decisions(), inventories)
}
