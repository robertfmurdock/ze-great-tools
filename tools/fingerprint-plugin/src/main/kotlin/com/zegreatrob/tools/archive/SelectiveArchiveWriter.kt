package com.zegreatrob.tools.archive

import com.zegreatrob.tools.PublicationAction
import com.zegreatrob.tools.PublishedFile
import com.zegreatrob.tools.PublishedModule
import com.zegreatrob.tools.PublishedOrigin
import com.zegreatrob.tools.StagingPlan
import com.zegreatrob.tools.decisions
import com.zegreatrob.tools.fileDigest
import com.zegreatrob.tools.parseManifest
import com.zegreatrob.tools.parseReleaseRecord
import com.zegreatrob.tools.readReleaseRecord
import com.zegreatrob.tools.verifyStagedOutputs
import org.gradle.api.Incubating
import java.io.File
import java.security.MessageDigest
import java.util.Collections
import java.util.zip.ZipEntry

/** One-time migration from a reviewed uniform release capture. Never used as recovery fallback. */
@Incubating
fun bootstrapSelectiveArchive(uniformRecord: File, approvedRecordSha256: String): SelectiveArchive {
    val bytes = uniformRecord.readBytes()
    require(MessageDigest.getInstance("SHA-256").digest(bytes).toHexString() == approvedRecordSha256) { "Uniform capture does not match approval" }
    val record = bytes.decodeToString(throwOnInvalidSequence = true).parseReleaseRecord()
    val paths = record.archivePaths()
    require(
        record.inventories.values.all { it.version == record.candidate } &&
            record.assignments.values.all { it.version == record.candidate && it.action == PublicationAction.RETAIN && it.reason == "uniform release" },
    ) { "Expected an approved uniform release capture" }
    val origins = record.assignments.keys.map { "${record.candidate}\t$it" }.sorted()
    return SelectiveArchive(record, approvedRecordSha256, paths.mapValues { it.value.comparison.digest }, emptyMap(), origins)
}

/** Seal a completed selective stage, returning the SHA-256 to review for this new release. */
@Incubating
fun SelectiveArchive.writeSelectiveArchive(stage: File, repository: File, target: File): String {
    val file = stage.resolve("release.record")
    val next = file.readReleaseRecord()
    val paths = next.archivePaths()
    require(stable.matches(next.candidate) && newer(next.candidate, record.candidate))
    require(next.assignments.mapValues { it.value.owner } == record.assignments.mapValues { it.value.owner }) { "Producer selection changed" }
    require(
        stage.resolve("plan.tsv").decisions() == next.assignments && next.inventories.all { (name, manifest) ->
            parseManifest(stage.resolve("$name.tsv").readLines(), name) == manifest
        },
    ) { "Staged plan differs from release record" }
    val staging = StagingPlan(stage)
    val advances = next.assignments.filterValues { it.action == PublicationAction.ADVANCE }
    val history = origins + advances.keys.map { "${next.candidate}\t$it" }.sorted()
    val signed = paths.keys.flatMap { listOf(it, "$it.asc") }.associateWith { repository.checkedFile(it).digest() }
    val payloads = paths.mapValues { (path, item) ->
        if (item.id !in advances) {
            require(
                item.version == record.assignments.getValue(item.id).version && signed.getValue(path) == digests[path] &&
                    (signatures.isEmpty() || signatures[path] == signed.getValue("$path.asc")),
            ) { "Retained publication differs from approved origin for $path" }
        }
        signed.getValue(path)
    }
    val retained = record.archivePaths().filterValues { it.id !in advances }
    require(retained.keys == paths.filterValues { it.id !in advances }.keys) { "Missing retained files" }
    advances.keys.forEach { staging.verifyStagedOutputs(it, next.candidate, repository) }
    val digest = file.fileDigest()
    var approval = ""
    target.atomicArchive({ zip ->
        zip.text("release.record", file.readText())
        zip.text("origins.tsv", history.joinToString("\n", postfix = "\n"))
        zip.text("files.tsv", paths.fileIndex())
        zip.text("staged.sha256", payloads.stagedIndex(digest))
        signed.keys.forEach { path ->
            zip.putNextEntry(ZipEntry("repository/$path"))
            repository.checkedFile(path).inputStream().use { it.copyTo(zip) }
        }
    }) { saved ->
        approval = saved.digest()
        val result = readSelectiveArchive(saved, next.candidate, approval)
        require(result.record == next && result.signatures.all { (path, hash) -> signed["$path.asc"] == hash }) { "Changed selective stage" }
    }
    return approval
}

private fun File.checkedFile(path: String): File = resolve(path).also {
    require(it.isFile && it.canonicalFile == canonicalFile.resolve(path)) { "Missing or unsafe file $path" }
}

/** Recheck restored bytes and snapshot all modules before handing them to PublishedDelivery.central. */
@Incubating
fun SelectiveArchive.requiredPublications(repository: File): List<PublishedModule<PublishedOrigin>> {
    require(signatures.isNotEmpty()) { "Recover an approved signed archive before delivery" }
    val deployments = origins.groupBy({ it.substringBefore('\t') }, { it.substringAfter('\t') }).mapValues { (origin, names) ->
        object : PublishedOrigin {
            override val version = origin
            override val deployed = Collections.unmodifiableSet(names.toSet())
        }
    }
    fun snapshot(path: String, expected: String): PublishedFile {
        val bytes = repository.checkedFile(path).readBytes()
        require(MessageDigest.getInstance("SHA-256").digest(bytes).toHexString() == expected) { "Changed recovered file $path" }
        return ArchivedFile(bytes, expected)
    }
    val paths = record.archivePaths().entries.groupBy { it.value.id }
    return Collections.unmodifiableList(
        record.assignments.map { (id, assignment) ->
            object : PublishedModule<PublishedOrigin> {
                override val name = id.toString()
                override val archive = deployments.getValue(assignment.version)
                override val files = paths.getValue(id).flatMap { (path, _) ->
                    listOf(path to snapshot(path, digests.getValue(path)), "$path.asc" to snapshot("$path.asc", signatures.getValue(path)))
                }.toMap().let(Collections::unmodifiableMap)
            }
        },
    )
}
