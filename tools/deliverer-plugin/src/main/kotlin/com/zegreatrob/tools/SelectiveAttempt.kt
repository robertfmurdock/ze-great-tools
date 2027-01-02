package com.zegreatrob.tools

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** One writer, a protected local store and a file-backed origin for isolated rehearsals. */
internal class SelectiveAttempt(
    private val root: File,
    private val build: File,
    private val state: File,
    private val repository: File,
    private val keyring: File,
    builds: Set<String>,
    private val previousTag: String,
    private val toolchain: String,
) {
    private val aggregate = listOf("aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log").map { "candidate/$it" }
    private val files = aggregate + listOf("verified/release.record", "verified/delivery.tsv") +
        (builds.map { "$it.tsv" } + listOf("plan.tsv", "prerequisites.txt", "destinations.tsv", "release.record", "staging.txt")).map { "selective/$it" }

    init {
        require(state.isAbsolute && !state.canonicalFile.startsWith(root.canonicalFile) && !repository.canonicalFile.startsWith(root.canonicalFile))
        require(builds.all { File(it).name == it })
    }

    private fun directory(candidate: String): File {
        require(candidate.matches(Regex("[a-zA-Z0-9][a-zA-Z0-9._+-]*")) && "SNAPSHOT" !in candidate)
        return state.resolve(candidate)
    }

    private val head = git("rev-parse", "HEAD")
    private val remote = origin()

    fun identity() = listOf(
        head,
        previousTag,
        remote,
        state.canonicalPath,
        repository.canonicalPath,
        keyring.fileDigest(),
        toolchain,
    )

    fun verifyAggregate(candidate: String, expected: String?) {
        val hashes = aggregate.map { build.resolve(it).also { asset -> require(asset.length() > 0) }.fileDigest() }
        require((listOf(candidate) + hashes).joinToString(":") == expected) { "Unverified aggregate for $candidate" }
    }

    private fun File.advancing(candidate: String): List<Coordinate> {
        val record = resolve("selective/release.record").readReleaseRecord()
        require(record.candidate == candidate)
        return record.assignments.filterValues { it.action == PublicationAction.ADVANCE }.keys.sortedBy { it.toString() }
    }

    private fun File.attemptFiles(candidate: String): List<File> = files.map { resolve(it) } + advancing(candidate).flatMap { id ->
        val local = resolve("selective/local").mavenDirectory(id, candidate)
        listOf(local.resolve("candidate"), local.resolve("metadata"))
    }

    private fun File.entry(base: File): String {
        val name = relativeTo(base)
        require(isFile && !name.startsWith("..") && canonicalFile == base.canonicalFile.resolve(name)) { "Missing or unsafe attempt file $this" }
        return "$name\t${fileDigest()}"
    }

    private fun checkpoint(base: File, candidate: String): String {
        val evidence = base.attemptFiles(candidate).map { it.entry(base) }
        val staged = base.advancing(candidate).flatMap { id ->
            val entries = repository.mavenDirectory(id, candidate).listFiles().orEmpty().sorted()
            require(entries.isNotEmpty()) { "Missing staged $id" }
            entries.map { it.entry(repository) }
        }
        return (listOf("approved", candidate) + identity() + evidence + staged).joinToString("\n")
    }

    private fun copy(from: File, to: File, candidate: String) {
        from.attemptFiles(candidate).forEach { source ->
            val name = source.relativeTo(from)
            val target = to.resolve(name)
            require(!name.startsWith("..") && source.canonicalFile == from.canonicalFile.resolve(name) && target.canonicalFile == to.canonicalFile.resolve(name))
            source.copyTo(target)
        }
    }

    fun save(candidate: String) {
        val target = directory(candidate)
        require(!target.exists()) { "Attempt already saved for $candidate" }
        state.mkdirs()
        val scratch = Files.createTempDirectory(state.toPath(), ".saving-").toFile()
        try {
            copy(build, scratch, candidate)
            scratch.resolve("approval").writeText(checkpoint(scratch, candidate))
            Files.move(scratch.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            scratch.deleteRecursively()
        }
    }

    fun verify(candidate: String, restore: Boolean = false): Boolean {
        val saved = directory(candidate)
        val approval = saved.resolve("approval")
        require(approval.isFile && approval.readText() == checkpoint(saved, candidate)) { "Missing or changed approved attempt for $candidate" }
        val pushed = checkTag(candidate)
        if (restore) copy(saved, build, candidate)
        require(approval.readText() == checkpoint(build, candidate)) { "Changed selective attempt for $candidate" }
        return pushed
    }

    private fun origin(): String {
        val remote = git("remote", "get-url", "--push", "--all", "origin")
        require(File(remote).isAbsolute && File(remote).isDirectory && '\n' !in remote) { "Expected a single local origin" }
        return File(remote).canonicalPath
    }

    fun checkTag(candidate: String): Boolean {
        val ref = "refs/tags/$candidate"
        require(head == git("rev-parse", "HEAD") && remote == origin()) { "Changed selective release source or origin" }
        if (git("tag", "--list", candidate).isNotEmpty()) {
            require(git("rev-parse", "$ref^{}") == head) { "Conflicting local tag $candidate" }
        }
        val refs = git("ls-remote", remote, ref, "$ref^{}").lines().filter { it.isNotEmpty() }
            .associate { it.substringAfter('\t') to it.substringBefore('\t') }
        if (refs.isEmpty()) return false
        require((refs["$ref^{}"] ?: refs[ref]) == head) { "Conflicting remote tag $candidate" }
        return true
    }

    fun verifyForDelivery(candidate: String, resuming: Boolean) {
        val pushed = verify(candidate)
        require(!resuming || pushed) { "Missing remote tag $candidate" }
    }

    fun ensurePushed(candidate: String) {
        if (!verify(candidate)) {
            val ref = "refs/tags/$candidate"
            if (git("tag", "--list", candidate).isEmpty()) git("tag", "-a", candidate, "-m", candidate, head)
            git("push", "--no-follow-tags", remote, "$ref:$ref")
            require(checkTag(candidate)) { "Missing remote tag $candidate" }
        }
    }

    private fun git(vararg args: String): String {
        val process = ProcessBuilder("git", "-c", "protocol.allow=never", "-c", "protocol.file.allow=always", *args).directory(root).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        val result = process.inputStream.bufferedReader().use { it.readText().trim() }
        require(process.waitFor() == 0) { "Cannot verify selective release Git state" }
        return result
    }
}
