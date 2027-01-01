package com.zegreatrob.tools.archive

import com.zegreatrob.tools.archive.internal.PublicationFile
import com.zegreatrob.tools.archive.internal.markerId
import com.zegreatrob.tools.archive.internal.moduleReferences
import com.zegreatrob.tools.archive.internal.pomReferences
import com.zegreatrob.tools.markerTarget
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

internal fun ArchivePublication.verifyCentral(archive: File, origin: String, sha: String, assignments: Map<String, String>): List<PublicationFile> {
    ZipFile(archive).use { zip ->
        val inventory = zip.lines("inventory.tsv")
        require(inventory.first() == "Central-v1\t$origin\t$sha") { "Wrong source revision for $origin" }
        val rows = inventory.drop(1).map { PublicationFile(it, build) }
        require(rows.all { stable.matches(it.version) && ".." !in it.coordinate })
        val versions = rows.groupBy { it.coordinate }.mapValues { (_, files) -> files.map { it.version }.distinct().single() }
        val deployed = rows.filter { it.version == origin }
        zip.verifyFiles(deployed)
        fun assigned(dependency: String) = assignments[dependency]?.takeIf { it == versions[dependency] }
        // A historical deployment can include other coordinates that have advanced since then.
        assignments.filterValues { it == origin }.keys.forEach { name ->
            val files = deployed.filter { it.coordinate == name }
            val pom = files.singleOrNull { it.extension == "pom" }
            require(pom != null) { "Missing unique POM for $name at $origin" }
            zip.withDescriptor(pom.mavenPath()) { file ->
                val references = pomReferences(file, name, origin, ::assigned)
                if (markerId(name) != null) {
                    val target = references.singleOrNull()
                    require(
                        target != null && target != name && file.markerTarget() == "$target:$origin" &&
                            deployed.any { it.coordinate == target && it.project == pom.project },
                    ) { "Invalid marker target for $name" }
                }
            }
            files.filter { it.extension == "module" }.forEach { module ->
                zip.withDescriptor(module.mavenPath()) { moduleReferences(it, ::assigned) }
            }
        }
        return deployed
    }
}

private fun ZipFile.lines(name: String) = getInputStream(requireNotNull(getEntry(name)) { "Missing $name" }).bufferedReader().use { it.readLines() }

private fun ZipFile.verifyFiles(deployed: List<PublicationFile>) {
    val paths = deployed.associateBy { it.mavenPath() }
    require(paths.size == deployed.size) { "Duplicate Maven file in inventory" }
    val files = checkedFileList(paths.keys)
    files.forEach { (path, expected) ->
        val digest = MessageDigest.getInstance("SHA-256")
        val count = DigestInputStream(getInputStream(getEntry(path)), digest).use { it.transferTo(OutputStream.nullOutputStream()) }
        if (path.endsWith(".asc")) require(count > 0) { "Empty signature for ${path.removeSuffix(".asc")}" }
        val artifact = paths[path]
        require(
            digest.digest().toHexString() == expected && (artifact == null || (artifact.digest == expected && artifact.bytes == count)),
        ) { "Corrupt Maven file $path" }
    }
}

private fun ZipFile.checkedFileList(paths: Set<String>): Map<String, String> {
    val required = paths + paths.map { "$it.asc" }
    val allowed = required + required.flatMap { path -> listOf(".md5", ".sha1", ".sha256", ".sha512").map { path + it } }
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
