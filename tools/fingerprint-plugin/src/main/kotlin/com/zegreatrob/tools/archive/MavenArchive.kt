package com.zegreatrob.tools.archive

import com.zegreatrob.tools.PublishedFile
import com.zegreatrob.tools.PublishedModule
import com.zegreatrob.tools.PublishedOrigin
import com.zegreatrob.tools.archive.internal.PublicationFile
import com.zegreatrob.tools.archive.internal.markerId
import com.zegreatrob.tools.archive.internal.readVersions
import com.zegreatrob.tools.archive.internal.validateMetadata
import org.gradle.api.Incubating
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Collections
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal val checksums = listOf(".md5", ".sha1", ".sha256", ".sha512")

internal class ArchivedFile(private val payload: ByteArray, override val digest: String) : PublishedFile {
    override val bytes get() = payload.copyOf()
}

/** A verified Central-v1 origin. The release owner authenticates the ZIP and the signer separately. */
@Incubating
class MavenArchive internal constructor(
    override val version: String,
    val sha: String,
    assignments: Map<String, String>,
    internal val deployedRows: List<PublicationFile>,
    private val files: Map<String, PublishedFile>,
    private val dependencies: Map<String, Set<String>>,
) : PublishedOrigin {
    val versions: Map<String, String> = Collections.unmodifiableMap(assignments)
    override val deployed: Set<String> = Collections.unmodifiableSet(versions.filterValues { it == version }.keys)

    fun publication(name: String): Map<String, PublishedFile> {
        require(name in deployed) { "$name not deployed by $version" }
        val prefix = deployedRows.first { it.coordinate == name }.mavenPath().substringBeforeLast('/') + "/"
        return Collections.unmodifiableMap(files.filterKeys { it.startsWith(prefix) })
    }

    fun references(name: String): Set<String> = Collections.unmodifiableSet(dependencies.getValue(name))

    fun verifyPluginJar(project: String, jar: File) {
        val binary = deployedRows.single { it.project == project && it.extension == "jar" && it.role.last().isEmpty() }
        require(binary.digest == jar.digest()) { "Portal binary differs from release for $project" }
    }
}

/** Read one authenticated origin. Use recoverMavenRelease for a complete release. */
@Incubating
fun ArchivePublication.readMavenArchive(origin: String, archive: File): MavenArchive = verifiedCentral(archive, origin, expectedRevision = null, approved = null)

/** Snapshot the final inventory after checking the producer's assigned descriptors. */
@Incubating
fun PublicationAssignment.verifyMavenGeneration(inventory: File, producer: File): VerifiedMavenGeneration = VerifiedMavenGeneration(this, validateMetadata(inventory, candidate, producer))

@Incubating
class VerifiedMavenGeneration internal constructor(
    internal val assignment: PublicationAssignment,
    internal val rows: List<PublicationFile>,
)

/** Package this generation's advances. Retained coordinates reference their signed originals. */
@Incubating
fun VerifiedMavenGeneration.writeMavenArchive(repository: File, revision: String, target: File) {
    val candidate = assignment.candidate
    val paths = rows.filter { it.version == candidate }.flatMap { row ->
        val path = row.mavenPath()
        listOf(path, "$path.asc").flatMap { file ->
            listOf(file) + checksums.map { file + it }.filter { repository.resolve(it).isFile }
        }
    }
    require(paths.isNotEmpty() && paths.distinct().size == paths.size)
    val staged = repository.walk().filter { it.isFile && it.parentFile.name == candidate }.map { it.relativeTo(repository).invariantSeparatorsPath }.toSet()
    require(staged == paths.toSet()) { "Staged files differ from recovery inventory" }
    target.atomicArchive({ zip ->
        zip.text("inventory.tsv", "Central-v1\t$candidate\t$revision\n" + rows.joinToString("\n") { it.line })
        zip.text("files.tsv", paths.joinToString("\n") { "$it\t${repository.resolve(it).digest()}" })
        paths.forEach { path ->
            zip.putNextEntry(ZipEntry(path))
            repository.resolve(path).inputStream().use { it.copyTo(zip) }
        }
    }) { saved ->
        require(assignment.policy.verifiedCentral(saved, candidate, revision, null).versions == assignment.versions) { "Archive differs from approved assignment" }
    }
}

internal fun ZipOutputStream.text(name: String, content: String) {
    putNextEntry(ZipEntry(name))
    write(content.toByteArray())
}

internal fun File.atomicArchive(write: (ZipOutputStream) -> Unit, verify: (File) -> Unit) {
    val target = absoluteFile.toPath()
    Files.createDirectories(target.parent)
    val part = Files.createTempFile(target.parent, "archive-", ".part")
    try {
        ZipOutputStream(Files.newOutputStream(part).buffered()).use(write)
        require(Files.size(part) < 2L * 1024 * 1024 * 1024) { "GitHub release asset exceeds size limit" }
        verify(part.toFile())
        Files.move(part, target, StandardCopyOption.ATOMIC_MOVE)
    } finally {
        Files.deleteIfExists(part)
    }
}

@Incubating
class RequiredPublication internal constructor(override val name: String, override val archive: MavenArchive) : PublishedModule<MavenArchive> {
    override val files = archive.publication(name)
    val plugin = markerId(name)
}

/** Load each authenticated origin once and resolve the entire approved record before preparing delivery. */
@Incubating
fun ArchivePublication.recoverMavenRelease(version: String, approvedRecord: String, load: (String) -> File): List<RequiredPublication> {
    require(stable.matches(version))
    val record = requireNotNull(readVersions(version, approvedRecord)) { "Invalid publication versions for $version" }
    val central = record.entries.filterKeys { it.channel == Channel.Central }.mapKeys { it.key.name }
    val plugins = record.entries.filterKeys { it.channel == Channel.Portal && it.name != independentPlugin }.mapKeys { it.key.name }
    require(central.isNotEmpty() && plugins.keys == central.keys.mapNotNull(::markerId).toSet())
    val archives = mutableMapOf<String, MavenArchive>()
    val visited = mutableSetOf<String>()
    val result = mutableListOf<RequiredPublication>()
    fun visit(name: String) {
        // Multiplatform variants can refer back to their root in the same deployment.
        if (!visited.add(name)) return
        val version = requireNotNull(central[name]) { "Unknown origin for $name" }
        require(version.origin == version.number && !newer(version.number, record.release))
        val archive = archives.getOrPut(version.origin) { readMavenArchive(version.origin, load(version.origin)) }
        val publication = RequiredPublication(name, archive)
        publication.plugin?.let { require(plugins[it] == version) { "Portal version differs for $it" } }
        archive.references(name).forEach {
            require(archive.versions[it] == central[it]?.number) { "Version conflict for $it in $name" }
            visit(it)
        }
        result.add(publication)
    }
    central.keys.forEach(::visit)
    archives[record.release]?.let { release ->
        require(release.versions == central.mapValues { it.value?.number }) { "Archive differs from published version record" }
    }
    return Collections.unmodifiableList(result)
}
