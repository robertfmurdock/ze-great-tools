package com.zegreatrob.tools.plugins

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

private const val BOM = "com.zegreatrob.tools:tools-bom"
internal const val FORMAT = "Central-v1"
private val revision = Regex("[0-9a-f]{40}")
internal val checksums = listOf(".md5", ".sha1", ".sha256", ".sha512")

internal fun writeArchive(target: File, version: String, sha: String, rows: List<PublicationFile>, files: Map<String, File>) {
    require(stable.matches(version) && revision.matches(sha))
    ZipOutputStream(target.outputStream().buffered()).use { zip ->
        zip.putNextEntry(ZipEntry("inventory.tsv"))
        zip.write(("$FORMAT\t$version\t$sha\n" + rows.joinToString("\n") { it.line }).toByteArray())
        zip.putNextEntry(ZipEntry("files.tsv"))
        zip.write(files.entries.joinToString("\n") { (path, file) -> "$path\t${file.digest()}" }.toByteArray())
        files.forEach { (path, file) ->
            zip.putNextEntry(ZipEntry(path))
            file.inputStream().use { it.copyTo(zip) }
        }
    }
    require(target.length() < 2L * 1024 * 1024 * 1024) { "GitHub release asset exceeds size limit" }
}

internal class ArchivedFile(val file: File, val bytes: ByteArray, val digest: String)

internal class MavenArchive(val version: String, val sha: String, val rows: List<PublicationFile>, val files: Map<String, ArchivedFile>) {
    val versions = rows.groupBy { it.coordinate }.mapValues { (_, group) -> group.map { it.version }.distinct().single() }

    fun publication(name: String): Map<String, ArchivedFile> {
        require(versions[name] == version) { "$name not deployed by $version" }
        val prefix = rows.first { it.coordinate == name }.mavenPath().substringBeforeLast('/') + "/"
        return files.filterKeys { it.startsWith(prefix) }
    }

    fun references(name: String): Set<String> {
        val payload = publication(name)
        val pom = payload.filterKeys { it.endsWith(".pom") }.values.single()
        val module = payload.filterKeys { it.endsWith(".module") }.values.singleOrNull()
        return pomReferences(pom.file, name, version, versions::get) + module?.let { moduleReferences(it.file, versions::get) }.orEmpty()
    }
}

internal fun readArchive(version: String, asset: File, directory: File): MavenArchive = ZipFile(asset).use { zip ->
    fun lines(name: String) = zip.getInputStream(zip.getEntry(name)).bufferedReader().readLines()
    val inventory = lines("inventory.tsv")
    val header = inventory.first().split('\t')
    require(header.take(2) == listOf(FORMAT, version) && revision.matches(header[2]))
    val rows = inventory.drop(1).map(::PublicationFile)
    require(rows.all { stable.matches(it.version) && ".." !in it.coordinate })
    val paths = rows.filter { it.version == version }.associateBy { it.mavenPath() }
    val required = paths.keys + paths.keys.map { "$it.asc" }
    val allowed = required + required.flatMap { path -> checksums.map { path + it } }
    val records = lines("files.tsv")
    val files = records.associate { line ->
        val (path, digest) = line.split('\t')
        require(path in allowed) { "Unexpected Maven file $path" }
        val file = directory.resolve(path)
        file.parentFile.mkdirs()
        val bytes = zip.getInputStream(zip.getEntry(path)).use { it.readBytes() }
        file.writeBytes(bytes)
        require(MessageDigest.getInstance("SHA-256").digest(bytes).toHexString() == digest && (paths[path]?.digest ?: digest) == digest) { "Corrupt Maven file $path" }
        path to ArchivedFile(file, bytes, digest)
    }
    require(files.size == records.size && files.keys.containsAll(required)) { "Incomplete signed Maven archive for $version" }
    MavenArchive(version, header[2], rows, files)
}

internal enum class Availability { PRESENT, MISSING, CONFLICT, UNCERTAIN }

internal class MavenRecovery(val states: Map<String, Availability>, private val missing: Map<String, ByteArray>, val problems: Map<String, String>) {
    fun retryFiles(): Map<String, ByteArray> {
        require(states.entries.single { it.key.startsWith("$BOM:") }.value == Availability.PRESENT) { "Confirm the published BOM before repair" }
        require(states.values.all { it == Availability.PRESENT || it == Availability.MISSING }) {
            "Check conflicting files, partial publication and pending staging operations before retry"
        }
        return missing
    }
}

internal fun recovery(version: String, asset: (String) -> File, directory: File, remote: (String) -> String?): MavenRecovery {
    require(stable.matches(version)) { "Expected the published BOM version in X.Y.Z form" }
    val archives = mutableMapOf<String, MavenArchive>()
    fun archive(origin: String) = archives.getOrPut(origin) { readArchive(origin, asset(origin), directory.resolve(origin)) }
    val release = try {
        archive(version)
    } catch (failure: Exception) {
        throw IllegalStateException("Cannot verify $BOM:$version. Check central.zip at $version, access and digest.", failure)
    }
    require(release.versions[BOM] == version) { "BOM omitted for $version. Select the actual published BOM version." }
    val problems = mutableMapOf<String, String>()
    val states = linkedMapOf<String, Availability>()
    val missing = mutableMapOf<String, ByteArray>()
    fun visit(name: String) {
        val origin = release.versions.getValue(name)
        val gav = "$name:$origin"
        if (gav in states) return
        val source = try {
            archive(origin)
        } catch (failure: Exception) {
            states[gav] = Availability.UNCERTAIN
            problems[gav] = "Check central.zip at $origin, access and digest. ${failure.message}"
            return
        }
        val files = source.publication(name)
        val state = availability(files, remote)
        states[gav] = state
        if (state == Availability.MISSING) missing.putAll(files.mapValues { it.value.bytes })
        source.references(name).forEach {
            require(source.versions[it] == release.versions[it]) { "Version conflict for $it in $gav" }
            visit(it)
        }
    }
    visit(BOM)
    return MavenRecovery(states, missing, problems)
}

private fun availability(files: Map<String, ArchivedFile>, remote: (String) -> String?): Availability {
    val payload = files.filterKeys { path -> checksums.none(path::endsWith) }
    val results = payload.map { (path, file) ->
        try {
            when (remote(path)) {
                null -> Availability.MISSING
                file.digest -> Availability.PRESENT
                else -> Availability.CONFLICT
            }
        } catch (_: java.io.IOException) {
            Availability.UNCERTAIN
        }
    }
    if (Availability.CONFLICT in results) return Availability.CONFLICT
    val state = results.distinct().singleOrNull() ?: Availability.UNCERTAIN
    if (state != Availability.MISSING) return state
    val directory = payload.keys.first().substringBeforeLast('/') + "/"
    return try {
        if (remote(directory) == null && (files.keys - payload.keys).all { remote(it) == null }) Availability.MISSING else Availability.UNCERTAIN
    } catch (_: java.io.IOException) {
        Availability.UNCERTAIN
    }
}

internal fun distribution(archive: MavenArchive, status: String?, stagingClear: Boolean, remote: (String) -> String?): Map<String, ByteArray> {
    if (!stagingClear) {
        if (status == "success") return emptyMap()
        require(status == null) { "Check $status Central delivery of ${archive.version} before confirming --staging-clear" }
        return archive.files.mapValues { it.value.bytes }
    }
    return missingPublications(archive, remote)
}

private fun missingPublications(archive: MavenArchive, remote: (String) -> String?): Map<String, ByteArray> = buildMap {
    archive.versions.filterValues { it == archive.version }.keys.forEach { name ->
        val files = archive.publication(name)
        when (val state = availability(files, remote)) {
            Availability.PRESENT -> Unit
            Availability.MISSING -> putAll(files.mapValues { it.value.bytes })
            else -> error("$state $name:${archive.version}. Inspect Central and staging before retry.")
        }
    }
}
