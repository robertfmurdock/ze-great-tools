package com.zegreatrob.tools.npm

import java.io.File
import java.security.MessageDigest
import java.util.HexFormat

class ApprovedNpmPackage(internal val name: String, internal val version: String, archive: File, sha256: String) {
    private val snapshot = archive.readBytes()
    internal val bytes get() = snapshot.copyOf()

    init {
        checkCoordinate(name, version)
        require(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(snapshot)) == sha256) { "Changed npm package $this" }
        val contents = snapshot.inputStream().packageContents(emptySet(), toString())
        require(contents.name == name && contents.version == version) { "Expected npm archive for $this" }
        require(contents.publishable) { "Cannot publish $this with private or publishConfig settings" }
    }

    override fun toString() = "$name@$version"
}

internal fun NpmRegistry.deliverApproved(
    packages: List<ApprovedNpmPackage>,
    submit: (ByteArray) -> Unit,
) = recover(packages, packages.map { it.toString() }.toSet(), submit)

internal fun NpmRegistry.recover(
    packages: List<ApprovedNpmPackage>,
    cleared: Set<String> = emptySet(),
    submit: (ByteArray) -> Unit = { error("No submission authorized") },
): Map<String, String> {
    require(packages.distinctBy { it.name }.size == packages.size) { "Duplicate npm targets" }
    require(packages.map { it.toString() }.containsAll(cleared)) { "Unknown npm retry clearance" }
    val missing = packages.filterNot { accepted(it) }
    missing.forEach { candidate ->
        check(candidate.toString() in cleared) { "Unconfirmed submission for $candidate" }
        require(candidate.version.newerThan(latest(candidate.name))) { "Refusing to replace latest with $candidate" }
    }
    missing.forEach { candidate -> publish(candidate, submit) }
    return packages.associate { it.name to it.version }
}

enum class NpmOperation { VERIFY, CHANGES, FIRST }

internal fun NpmRegistry.deliver(
    candidate: ApprovedNpmPackage,
    operation: NpmOperation,
    excluded: Set<String>,
    submit: (ByteArray) -> Unit,
): String {
    if (accepted(candidate)) return candidate.version
    when (operation) {
        NpmOperation.VERIFY -> error("Unconfirmed submission for $candidate")

        NpmOperation.FIRST -> require(absent(candidate.name)) { "Package already exists: ${candidate.name}" }

        NpmOperation.CHANGES -> {
            val comparison = compare(candidate.name, candidate.version, candidate.bytes, excluded)
            if (comparison.changes.isEmpty()) return comparison.baseline
        }
    }
    publish(candidate, submit)
    return candidate.version
}

private fun NpmRegistry.publish(candidate: ApprovedNpmPackage, submit: (ByteArray) -> Unit) {
    submit(candidate.bytes)
    check(accepted(candidate)) { "Unconfirmed submission for $candidate" }
}
