package com.zegreatrob.tools.archive

import com.zegreatrob.tools.PublishedFile
import com.zegreatrob.tools.archive.internal.PublicationFile
import com.zegreatrob.tools.archive.internal.assignedPom
import com.zegreatrob.tools.archive.internal.managedPomReferences
import com.zegreatrob.tools.archive.internal.markerId
import com.zegreatrob.tools.archive.internal.moduleReferences
import com.zegreatrob.tools.markerTarget
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

internal fun ArchivePublication.verifyCentral(archive: File, origin: String, sha: String, assignments: Map<String, String>): List<PublicationFile> = verifiedCentral(archive, origin, sha, assignments).deployedRows

internal fun ArchivePublication.verifiedCentral(
    archive: File,
    origin: String,
    expectedRevision: String?,
    approved: Map<String, String>?,
): MavenArchive {
    ZipFile(archive).use { zip ->
        val inventory = zip.lines("inventory.tsv")
        val sha = inventory.first().substringAfterLast('\t')
        require(stable.matches(origin) && sha.matches(Regex("[0-9a-f]{40}")) && (expectedRevision == null || expectedRevision == sha)) {
            "Wrong source revision for $origin"
        }
        require(inventory.first() == "Central-v1\t$origin\t$sha") { "Wrong source revision for $origin" }
        val rows = inventory.drop(1).map { PublicationFile(it, build) }
        require(rows.all { stable.matches(it.version) && ".." !in it.coordinate })
        val versions = rows.groupBy { it.coordinate }.mapValues { (_, files) -> files.map { it.version }.distinct().single() }
        versions.keys.forEach { name ->
            require(name.substringBefore(':') == group || markerId(name) != null) { "Unexpected managed group for $name" }
        }
        val deployed = rows.filter { it.version == origin }
        val payloads = zip.verifyFiles(deployed, save = approved == null)
        val assignments = approved ?: versions
        fun assigned(dependency: String) = assignments[dependency]?.takeIf { it == versions[dependency] }
        // A historical deployment can include other coordinates that have advanced since then.
        val references = assignments.filterValues { it == origin }.keys.associateWith { name ->
            val dependencies = mutableSetOf<String>()
            val files = deployed.filter { it.coordinate == name }
            val pom = files.singleOrNull { it.extension == "pom" }
            require(pom != null) { "Missing unique POM for $name at $origin" }
            zip.withDescriptor(pom.mavenPath()) { file ->
                val references = managedPomReferences(file.assignedPom(name, origin), name, ::assigned)
                dependencies.addAll(references)
                if (markerId(name) != null) {
                    val target = references.singleOrNull()
                    require(
                        target != null && target != name && file.markerTarget() == "$target:$origin" &&
                            deployed.any { it.coordinate == target && it.project == pom.project },
                    ) { "Invalid marker target for $name" }
                }
            }
            files.filter { it.extension == "module" }.forEach { module ->
                zip.withDescriptor(module.mavenPath()) { dependencies.addAll(moduleReferences(it, ::assigned)) }
            }
            dependencies.toSet()
        }
        return MavenArchive(origin, sha, versions, deployed, payloads, references)
    }
}

private fun ZipFile.lines(name: String) = getInputStream(requireNotNull(getEntry(name)) { "Missing $name" }).bufferedReader().use { it.readLines() }

private fun ZipFile.verifyFiles(deployed: List<PublicationFile>, save: Boolean): Map<String, PublishedFile> {
    val saved = mutableMapOf<String, PublishedFile>()
    val paths = deployed.associateBy { it.mavenPath() }
    require(paths.size == deployed.size) { "Duplicate Maven file in inventory" }
    val files = checkedFileList(paths.keys)
    files.forEach { (path, expected) ->
        val algorithms = checksums.filter { "$path$it" in files } + ".sha256"
        val digests = algorithms.distinct().associateWith { MessageDigest.getInstance(it.drop(1)) }
        val bytes = if (save) ByteArrayOutputStream() else null
        val stream = digests.values.fold(getInputStream(getEntry(path))) { input, digest -> DigestInputStream(input, digest) }
        val count = stream.use { it.transferTo(bytes ?: OutputStream.nullOutputStream()) }
        val hashes = digests.mapValues { it.value.digest().toHexString() }
        if (path.endsWith(".asc")) require(count > 0) { "Empty signature for ${path.removeSuffix(".asc")}" }
        val artifact = paths[path]
        require(
            hashes.getValue(".sha256") == expected && (artifact == null || (artifact.digest == expected && artifact.bytes == count)),
        ) { "Corrupt Maven file $path" }
        hashes.forEach { (suffix, hash) ->
            val sidecar = getEntry("$path$suffix")
            if (sidecar != null) {
                require(sidecar.size in 1..256)
                val checksum = getInputStream(sidecar).bufferedReader().use { it.readText().trim() }
                require(checksum.equals(hash, ignoreCase = true)) { "Wrong checksum for $path$suffix" }
            }
        }
        if (bytes != null) saved[path] = ArchivedFile(bytes.toByteArray(), expected)
    }
    return saved
}

private fun ZipFile.checkedFileList(paths: Set<String>): Map<String, String> {
    val required = paths + paths.map { "$it.asc" }
    val allowed = required + required.flatMap { path -> checksums.map { path + it } }
    val records = lines("files.tsv")
    val files = records.associate {
        val fields = it.split('\t')
        require(fields.size == 2 && fields.first() in allowed) { "Unexpected Maven file $it" }
        fields.first() to fields.last()
    }
    val names = entries().asSequence().map { it.name }.toList()
    require(
        files.size == records.size && files.keys.containsAll(required) &&
            names.size == files.size + 2 && names.toSet() == files.keys + "files.tsv" + "inventory.tsv",
    ) { "Incomplete signed Maven archive" }
    return files
}

private fun ZipFile.withDescriptor(path: String, verify: (File) -> Unit) {
    // Only materialize metadata for the existing POM and Gradle module parsers, never a path from the ZIP.
    val descriptor = Files.createTempFile("central-", ".tmp")
    try {
        getInputStream(getEntry(path)).use { input -> descriptor.toFile().outputStream().use { input.copyTo(it) } }
        verify(descriptor.toFile())
    } finally {
        Files.delete(descriptor)
    }
}
