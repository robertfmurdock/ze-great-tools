package com.zegreatrob.tools.archive

import groovy.json.JsonSlurper
import java.io.File

internal data class ReleaseEvidence(val absence: String?, val identity: String)

internal fun releaseEvidence(version: String, directory: File?, absence: String?, requireListing: Boolean): ReleaseEvidence {
    if (absence != null) {
        require(absence in setOf("first-release", "unpublished", "missing-manifest", "missing-versions"))
        return ReleaseEvidence(absence, absence)
    }
    require(directory != null) { "Uncertain previous release" }
    val listing = directory.resolve("release.json")
    if (!listing.isFile) {
        require(!requireListing) { "Uncertain previous release: listing unavailable" }
        return ReleaseEvidence(null, "local")
    }
    val releases = JsonSlurper().parse(listing) as List<*>
    val identity = listing.digest() + directory.resolve("distribution.tsv").takeIf { it.isFile }?.digest().orEmpty()
    if (releases.isEmpty()) return ReleaseEvidence("unpublished", identity)
    val release = releases.single() as Map<*, *>
    require(release["tag_name"] == version)
    if (release["draft"] == true) return ReleaseEvidence("unpublished", identity)
    require(release["draft"] == false)
    val assets = (release["assets"] as List<*>).map { it as Map<*, *> }
    val required = mapOf("publication-fingerprints.tsv" to "missing-manifest", "publication-versions.tsv" to "missing-versions")
    for (name in required.keys) {
        val matches = assets.filter { it["name"] == name }
        if (matches.isEmpty()) continue
        val asset = matches.single()
        val file = directory.resolve(name)
        require(file.isFile && file.length() == (asset["size"] as Number).toLong()) { "Incomplete transfer of $name" }
        val digest = asset["digest"] as? String
        require(digest == null || digest == "sha256:${file.digest()}") { "Digest mismatch for $name" }
    }
    val missing = required.keys.firstOrNull { name -> assets.none { it["name"] == name } }
    if (missing != null) return ReleaseEvidence(required.getValue(missing), identity)
    return ReleaseEvidence(null, identity + required.keys.joinToString(":", prefix = ":") { directory.resolve(it).digest() })
}
