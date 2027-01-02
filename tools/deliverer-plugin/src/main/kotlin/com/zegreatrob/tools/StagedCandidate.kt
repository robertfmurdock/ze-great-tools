package com.zegreatrob.tools

import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.UUID

internal class StagedCandidate(
    private val staging: StagingFiles,
    private val id: Coordinate,
    private val version: String,
    private val repository: File,
    private val scratch: File,
) {
    constructor(staging: StagingPlan, id: Coordinate, version: String, repository: File, scratch: File) :
        this(staging.files(), id, version, repository, scratch)

    private val target = repository.mavenDirectory(id, version)
    private val pending = scratch.mavenDirectory(id, version)
    private val state = staging.records.resolve("local").mavenDirectory(id, version)
    private val attempt = state.resolve(scratch.name)
    private val proof = state.resolve("candidate")
    private val metadata = state.resolve("metadata")

    init {
        require(pending.normalize() == pending && pending.parentFile != scratch && pending.toPath().startsWith(scratch.toPath())) { "Unsafe Maven path for $id:$version" }
    }

    fun needsUpload(inputs: Set<File>): Boolean {
        val previous = state.listFiles().orEmpty().singleOrNull { it.name.startsWith(".selective-") }
        if (Files.exists(target.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            require(!Files.isSymbolicLink(target.toPath()))
            require(proof.isFile && proof.readText() == evidence(inputs, target)) { "Candidate evidence mismatch for $id:$version" }
            if (previous != null) finishIndex(previous)
            return false
        }
        previous?.let { discard(it) }
        state.mkdirs()
        Files.deleteIfExists(proof.toPath())
        Files.createFile(attempt.toPath())
        val index = target.parentFile.resolve("maven-metadata.xml")
        if (index.isFile) index.copyTo(pending.parentFile.resolve(index.name))
        return true
    }

    fun complete(inputs: Set<File>) {
        staging.verify(scratch, id)
        val updates = pending.parentFile.listFiles().orEmpty().filter { it.name.startsWith("maven-metadata.xml") }
        metadata.writeText(
            updates.joinToString("\n") { file ->
                "${file.name}\t${target.parentFile.resolve(file.name).fileDigest()}\t${file.fileDigest()}"
            },
        )
        // Save recovery evidence before the version becomes visible. A retry can finish just the index.
        proof.writeText(evidence(inputs, pending))
        target.parentFile.mkdirs()
        Files.move(pending.toPath(), target.toPath())
        finishIndex(attempt)
    }

    private fun File.attemptRoot(): File {
        val uuid = UUID.fromString(name.removePrefix(".selective-"))
        val root = repository.resolve(".selective-$uuid")
        require(root.canonicalFile == repository.canonicalFile.resolve(root.name))
        return root
    }

    private fun finishIndex(marker: File) {
        val directory = marker.attemptRoot().mavenDirectory(id, version).parentFile
        metadata.readLines().forEach { line ->
            val (name, before, after) = line.split('\t')
            require(name.startsWith("maven-metadata.xml") && File(name).name == name)
            val destination = target.parentFile.resolve(name)
            val update = directory.resolve(name)
            val current = destination.fileDigest()
            if (current != after) {
                require(current == before && update.fileDigest() == after) { "Conflicting metadata for $id:$version" }
                Files.move(update.toPath(), destination.toPath(), ATOMIC_MOVE)
            }
        }
        discard(marker)
    }

    private fun discard(marker: File) {
        val root = marker.attemptRoot()
        val module = root.mavenDirectory(id, version).parentFile
        require(module.canonicalFile == root.canonicalFile.resolve(module.relativeTo(root)))
        // Other publications from this project may still need their own directories.
        if (module.exists()) {
            Files.walk(module.toPath()).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::delete) }
            generateSequence(module.parentFile) { it.parentFile }.takeWhile { it != root }.forEach { it.delete() }
        }
        root.delete()
        Files.delete(marker.toPath())
    }

    private fun evidence(inputs: Set<File>, directory: File): String {
        val staged = requireNotNull(directory.listFiles()).sorted()
        val producers = inputs.sorted()
        val hashes = (staging.inputs + producers + staged).associateWith { file ->
            require(file.isFile && !Files.isSymbolicLink(file.toPath()))
            file.fileDigest()
        }
        val signatures = staging.keyring?.let { ring ->
            val payloads = staging.roles.getValue(id).map { directory.requireArtifact(id, version, it) }
            ring.verifiedSignatures(payloads, inputs, hashes)
        }.orEmpty()
        fun exact(file: File) = "${file.name}\t${hashes.getValue(file)}"
        val producerEvidence = producers.map { file ->
            signatures[file]?.let { "${file.name}\t$it" } ?: exact(file)
        }
        return (staging.inputs.map(::exact) + producerEvidence + staged.map(::exact)).joinToString("\n")
    }
}

fun File.fileDigest(): String {
    if (!exists()) return "-"
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { it.copyTo(DigestOutputStream(OutputStream.nullOutputStream(), digest)) }
    return digest.digest().toHexString()
}

/** The candidate receipt starts with plan inputs and ends with the exact staged directory. */
internal fun StagingPlan.verifyStagedOutputs(id: Coordinate, version: String, repository: File) {
    val directory = repository.mavenDirectory(id, version)
    val proof = records.resolve("local").mavenDirectory(id, version).resolve("candidate")
    val lines = proof.readLines()
    val staged = requireNotNull(directory.listFiles()).sorted()
    fun exact(file: File): String {
        require(file.isFile && !Files.isSymbolicLink(file.toPath()))
        return "${file.name}\t${file.fileDigest()}"
    }
    require(
        staged.isNotEmpty() && lines.size >= inputs.size + staged.size &&
            lines.take(inputs.size) == inputs.map(::exact) && lines.takeLast(staged.size) == staged.map(::exact),
    ) { "Candidate evidence mismatch for $id:$version" }
}
