package com.zegreatrob.tools

import java.io.File

internal const val PORTAL = "@portal"

internal fun Coordinate.isMarker() = artifact == "$group.gradle.plugin"

internal fun ReleaseRecord.validateDestinations(repository: File, destinations: Map<String, File>) {
    require((destinations.values + repository).map { it.canonicalFile }.distinct().size == destinations.size + 1) { "Use separate staging and delivery repositories" }
    require(PORTAL in destinations || assignments.keys.none { it.isMarker() }) { "Missing Plugin Portal destination" }
}

internal fun File.recordDelivery(repository: File, destinations: Map<String, File>, keyring: File? = null) {
    val record = readReleaseRecord()
    record.validateDestinations(repository, destinations)
    val rows = buildList {
        add(deliveryHeader(keyring))
        record.eachArtifact(destinations, repository) { targets, path, label, marker ->
            val payload = repository.resolve(path)
            val hash = payload.fileDigest()
            keyring?.verifiedSigner(payload, "staging for $label")
            targets.forEach { (name, root) ->
                root.checkDelivery(path, hash, "$name for $label", keyring, marker)
                add("$name\t$path\t$hash")
            }
        }
    }
    resolveSibling("delivery.tsv").writeText(rows.joinToString("\n"))
}

internal fun File.verifyDelivery(record: ReleaseRecord, destinations: Map<String, File>, repository: File, keyring: File? = null) {
    val hashes = deliveryHashes(keyring)
    record.eachArtifact(destinations, repository) { targets, path, label, marker ->
        val expected = targets.keys.map { name ->
            requireNotNull(hashes[name to path]) { "Missing delivery at $name for $label" }
        }.distinct().singleOrNull()
        requireNotNull(expected) { "Conflicting delivery at ${targets.keys.sorted().joinToString()} for $label" }
        targets.forEach { (name, root) -> root.checkDelivery(path, expected, "$name for $label", keyring, marker) }
        if (repository !in targets.values) repository.checkDelivery(path, expected, "staging for $label", keyring)
    }
}

private fun ReleaseRecord.eachArtifact(
    destinations: Map<String, File>,
    repository: File,
    visit: (Map<String, File>, String, String, File?) -> Unit,
) {
    val maven = destinations.minus(PORTAL)
    require(maven.isNotEmpty()) { "Specify required delivery destinations" }
    inventories.values.forEach { inventory ->
        val plugins = inventory.publications.filterKeys { it.isMarker() }.values.map { it.owner.project }
        inventory.publications.forEach { (id, publication) ->
            val version = assignments.getValue(id).version
            val owner = publication.owner
            val targets = if (id.isMarker() || (owner.publication == "pluginMaven" && owner.project in plugins)) destinations else maven
            publication.files.keys.forEach { role ->
                val file = repository.mavenDirectory(id, version).artifact(id, version, role)
                visit(targets, file.relativeTo(repository).invariantSeparatorsPath, "$id:$version ($role)", file.markerPom(id, role))
            }
        }
    }
}

private fun File.deliveryHeader(keyring: File?) = if (keyring == null) {
    "delivered-v1\t${fileDigest()}"
} else {
    "signed-v1\t${fileDigest()}\t${keyring.fileDigest()}"
}

private fun File.deliveryHashes(keyring: File?): Map<Pair<String, String>, String> {
    val evidence = resolveSibling("delivery.tsv")
    require(evidence.isFile) { "Missing delivery evidence at $evidence" }
    val rows = evidence.readLines()
    require(rows.firstOrNull() == deliveryHeader(keyring)) { "Incomplete or mismatched delivery for $this (check release and trusted keyring)" }
    return buildMap {
        rows.drop(1).forEach { line ->
            val fields = line.split('\t')
            require(fields.size == 3 && put(fields[0] to fields[1], fields[2]) == null) { "Invalid or duplicate delivery evidence" }
        }
    }
}

internal fun File.markerPom(id: Coordinate, role: Role) = takeIf { id.isMarker() && role == Role("pom", "") }

internal fun File.checkDelivery(path: String, hash: String, label: String, keyring: File?, stagedMarker: File? = null) {
    val file = resolve(path)
    require(file.isFile && file.canonicalFile.startsWith(canonicalFile)) { "Delivery mismatch at $label" }
    require(file.fileDigest() == hash) {
        if (stagedMarker == null || !stagedMarker.isFile || stagedMarker.fileDigest() != hash) {
            "Delivery mismatch at $label"
        } else {
            val missing = if (keyring != null && !File("$file.asc").isFile) ". Missing signature at $label" else ""
            file.markerMismatch(stagedMarker, label) + missing
        }
    }
    keyring?.verifiedSigner(file, label)
}
