package com.zegreatrob.tools.archive

import com.zegreatrob.tools.Coordinate
import com.zegreatrob.tools.Evidence
import com.zegreatrob.tools.PublicationAction
import com.zegreatrob.tools.ReleaseRecord
import com.zegreatrob.tools.Role
import com.zegreatrob.tools.archive.internal.assignedPom
import com.zegreatrob.tools.artifact
import com.zegreatrob.tools.fileDigest
import com.zegreatrob.tools.isMarker
import com.zegreatrob.tools.markerTarget
import com.zegreatrob.tools.mavenDirectory
import com.zegreatrob.tools.readReleaseRecord
import com.zegreatrob.tools.verifyStagedPublication
import org.gradle.api.Incubating
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

@Incubating
class SelectiveArchive internal constructor(
    internal val record: ReleaseRecord,
    internal val recordDigest: String,
    internal val digests: Map<String, String>,
    internal val signatures: Map<String, String>,
    internal val origins: List<String>,
)

/** Restore the exact signed inventory into a new directory. Authenticate the digest and check signer trust separately. */
@Incubating
fun recoverSelectiveArchive(archive: File, candidate: String, approvedSha256: String, destination: File): SelectiveArchive = verifyArchive(archive, candidate, approvedSha256, destination.absoluteFile)

internal fun readSelectiveArchive(archive: File, candidate: String, approvedSha256: String) = verifyArchive(archive, candidate, approvedSha256, null)

private fun verifyArchive(archive: File, candidate: String, approval: String, destination: File?): SelectiveArchive {
    val scratch = if (destination == null) {
        Files.createTempDirectory("selective-")
    } else {
        require(!destination.exists()) { "Use a fresh recovery directory" }
        Files.createTempDirectory(destination.parentFile.toPath(), ".recover-")
    }.toFile()
    try {
        val snapshot = archive.copyTo(scratch.resolve("snapshot.zip"))
        require(snapshot.fileDigest() == approval) { "Archive does not match approval for $candidate" }
        val verified = ZipFile(snapshot).use { it.verifyInventory(scratch, candidate, destination != null) }
        Files.delete(snapshot.toPath())
        if (destination != null) Files.move(scratch.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE)
        return verified
    } finally {
        scratch.deleteRecursively()
    }
}

private val indexes = setOf("release.record", "origins.tsv", "files.tsv", "staged.sha256")

private fun ZipFile.verifyInventory(directory: File, candidate: String, extract: Boolean): SelectiveArchive {
    val members = entries().asSequence().map { it.name }.toList()
    require(members.size == members.toSet().size && members.containsAll(indexes)) { "Missing or duplicate archive entries" }
    indexes.forEach { name -> getInputStream(getEntry(name)).use { directory.resolve(name).outputStream().use(it::copyTo) } }
    val file = directory.resolve("release.record")
    val record = file.readReleaseRecord()
    require(record.candidate == candidate && stable.matches(candidate)) { "Wrong approved release for $candidate" }
    val paths = record.archivePaths()
    val expected = paths.keys.flatMap { listOf("repository/$it", "repository/$it.asc") } + indexes
    require(expected.size == expected.distinctBy { it.lowercase() }.size && members.toSet() == expected.toSet()) { "Wrong signed inventory for $candidate" }
    val origins = directory.resolve("origins.tsv").readLines()
    record.checkOrigins(origins)
    require(directory.resolve("files.tsv").readText() == paths.fileIndex()) { "Archive files differ from assignments" }
    val repository = directory.resolve("repository")
    val signatures = mutableMapOf<String, String>()
    val digests = paths.mapValues { (path, item) ->
        val target = repository.resolve(path)
        signatures[path] = hash("$path.asc", if (extract) File("$target.asc") else null)
        hash(path, target.takeIf { extract || item.role in descriptors })
    }
    val digest = file.fileDigest()
    require(directory.resolve("staged.sha256").readText() == digests.stagedIndex(digest)) { "Staged hashes differ from signed inventory" }
    val versions = record.assignments.mapValues { it.value.version }
    record.assignments.forEach { (id, assignment) ->
        val version = assignment.version
        val roles = paths.values.filter { it.id == id }.map { it.role }.toSet()
        repository.verifyStagedPublication(id, roles.intersect(descriptors), versions)
        val descriptor = repository.mavenDirectory(id, version).artifact(id, version, Role("pom", ""))
        if (id.isMarker()) {
            val target = descriptor.markerTarget()
            val implementation = record.assignments.filter { (other, decision) ->
                !other.isMarker() && decision.owner.project == assignment.owner.project && decision.owner.build == assignment.owner.build &&
                    decision.owner.publication == "pluginMaven" && decision.version == version
            }.keys.singleOrNull()
            require(implementation != null && target == "$implementation:$version") { "Invalid marker target for $id" }
        }
        descriptor.assignedPom(id.toString(), version)
    }
    return SelectiveArchive(record, digest, digests, signatures, origins)
}

private val descriptors = setOf(Role("pom", ""), Role("module", ""))

private fun ZipFile.hash(path: String, target: File?): String {
    val digest = MessageDigest.getInstance("SHA-256")
    target?.parentFile?.mkdirs()
    val bytes = DigestInputStream(getInputStream(getEntry("repository/$path")), digest).use { input ->
        (target?.outputStream() ?: OutputStream.nullOutputStream()).use { input.copyTo(it) }
    }
    require(bytes > 0) { "Empty signed file $path" }
    return digest.digest().toHexString()
}

internal data class AssignedArtifact(val id: Coordinate, val version: String, val role: Role, val comparison: Evidence)

internal fun ReleaseRecord.archivePaths(): Map<String, AssignedArtifact> {
    require(assignments.isNotEmpty())
    val fields = Regex("[A-Za-z0-9_-][A-Za-z0-9_.+-]*")
    val result = sortedMapOf<String, AssignedArtifact>()
    inventories.forEach { (build, manifest) ->
        require(fields.matches(build))
        manifest.publications.forEach { (id, publication) ->
            val version = assignments.getValue(id).version
            require(stable.matches(version) && publication.version == manifest.version)
            require(id.group.split('.').all(fields::matches) && fields.matches(id.artifact)) { "Unsafe Maven coordinate $id" }
            publication.files.forEach { (role, comparison) ->
                require(fields.matches(role.extension) && (role.classifier.isEmpty() || fields.matches(role.classifier)))
                val path = File(".").mavenDirectory(id, version).artifact(id, version, role).relativeTo(File(".")).invariantSeparatorsPath
                require(result.put(path, AssignedArtifact(id, version, role, comparison)) == null) { "Duplicate file $path" }
            }
        }
    }
    return result
}

private fun ReleaseRecord.checkOrigins(lines: List<String>) {
    val names = assignments.mapKeys { it.key.toString() }
    val latest = mutableMapOf<String, String>()
    lines.forEach { line ->
        val version = line.substringBefore('\t')
        val name = line.substringAfter('\t')
        require(name in names && stable.matches(version) && latest[name]?.let { newer(version, it) } != false) { "Conflicting origin $line" }
        latest[name] = version
    }
    names.forEach { (id, assignment) ->
        val version = assignment.version
        require(latest[id] == version && (assignment.action == PublicationAction.ADVANCE || newer(candidate, version))) { "Wrong origin for $id:$version" }
    }
}

internal fun Map<String, AssignedArtifact>.fileIndex() = entries.joinToString("") { (path, item) -> "${item.version}\t${item.id}\t$path\n" }
internal fun Map<String, String>.stagedIndex(digest: String) = entries.joinToString("", prefix = "$digest  release.record\n") { (path, hash) -> "$hash  $path\n" }
