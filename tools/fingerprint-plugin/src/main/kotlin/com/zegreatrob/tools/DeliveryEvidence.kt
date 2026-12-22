package com.zegreatrob.tools

import java.io.File

internal fun File.verifyDelivery(record: ReleaseRecord, destinations: Map<String, File>, repository: File) {
    require(destinations.isNotEmpty()) { "Specify required delivery destinations" }
    val hashes = deliveryHashes()
    record.inventories.values.forEach { inventory ->
        inventory.publications.forEach { (id, publication) ->
            val version = record.assignments.getValue(id).version
            publication.files.keys.forEach { role ->
                val file = repository.mavenDirectory(id, version).artifact(id, version, role)
                val path = file.relativeTo(repository).invariantSeparatorsPath
                val label = "$id:$version ($role)"
                val expected = destinations.keys.map { name ->
                    requireNotNull(hashes[name to path]) { "Missing delivery at $name for $label" }
                }.distinct().singleOrNull()
                requireNotNull(expected) { "Conflicting delivery at ${destinations.keys.sorted().joinToString()} for $label" }
                destinations.forEach { (name, root) -> root.checkDelivery(path, expected, "$name for $label") }
                if (repository !in destinations.values) repository.checkDelivery(path, expected, "staging for $label")
            }
        }
    }
}

private fun File.deliveryHashes(): Map<Pair<String, String>, String> {
    val evidence = resolveSibling("delivery.tsv")
    require(evidence.isFile) { "Missing delivery evidence at $evidence" }
    val rows = evidence.readLines()
    require(rows.firstOrNull() == "delivered-v1\t${fileDigest()}") { "Incomplete or mismatched delivery for $this" }
    return buildMap {
        rows.drop(1).forEach { line ->
            val fields = line.split('\t')
            require(fields.size == 3 && put(fields[0] to fields[1], fields[2]) == null) { "Invalid or duplicate delivery evidence" }
        }
    }
}

private fun File.checkDelivery(path: String, hash: String, label: String) {
    val file = resolve(path)
    require(file.isFile && file.canonicalFile.startsWith(canonicalFile) && file.fileDigest() == hash) { "Delivery mismatch at $label" }
}
