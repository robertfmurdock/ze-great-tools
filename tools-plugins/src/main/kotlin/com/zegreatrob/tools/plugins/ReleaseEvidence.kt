package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.archive.ArchiveDelivery
import com.zegreatrob.tools.archive.ArchiveEvidence
import com.zegreatrob.tools.archive.GitHubComparison
import com.zegreatrob.tools.archive.MissingArchive
import com.zegreatrob.tools.archive.archivePublication
import groovy.json.JsonSlurper
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.TaskProvider
import java.io.File

fun Project.toolsPublication(
    sources: FileCollection,
    accompanyingFiles: FileCollection,
    independentVersion: (String, String?, File) -> String,
): TaskProvider<Task> {
    val version = providers.environmentVariable("PREVIOUS_VERSION").orNull
    val commit = providers.environmentVariable("PREVIOUS_COMMIT").orNull
    val directory = providers.environmentVariable("PREVIOUS_ASSETS").orNull
    val absence = providers.environmentVariable("PUBLICATION_ABSENCE").orNull
    if (version != null && commit != null && directory != null && absence == null) {
        return archivePublication(archive, sources, GitHubComparison(REPO, version, commit, file(directory)), accompanyingFiles, independentVersion)
    }
    // Ordinary checks configure the same tasks without any release environment.
    return archivePublication(archive, sources, evidence = {
        require(absence == "first-release" && version == null && commit == null && directory == null) {
            "Repeat comparison with PREVIOUS_VERSION, PREVIOUS_COMMIT and PREVIOUS_ASSETS or confirm a first release"
        }
        ArchiveEvidence.firstRelease()
    }, accompanyingFiles, independentVersion)
}

internal fun stagedEvidence(version: String, directory: File, requireListing: Boolean): ArchiveEvidence {
    val listing = directory.resolve("release.json")
    if (requireListing || listing.isFile) {
        require(listing.isFile) { "Uncertain previous release: listing unavailable" }
        missingAsset(version, directory, listing)?.let { return ArchiveEvidence.missing(version, it) }
    }
    val history = directory.resolve(HISTORY)
    val deliveries = if (requireListing && history.isFile) {
        history.readLines().map { line ->
            val row = line.split('\t')
            require(row.size == 4) { "Malformed delivery history" }
            val (origin, channel, state, name) = row
            ArchiveDelivery(origin, Channel.valueOf(channel), name, DeliveryState.entries.find { it.name.lowercase() == state })
        }
    } else {
        emptyList()
    }
    return ArchiveEvidence.published(
        version,
        directory.resolve("publication-fingerprints.tsv").readText(),
        directory.resolve("publication-versions.tsv").readText(),
        deliveries,
    )
}

private fun missingAsset(version: String, directory: File, listing: File): MissingArchive? {
    val releases = JsonSlurper().parse(listing) as List<*>
    if (releases.isEmpty()) return MissingArchive.UNPUBLISHED
    val release = releases.single() as Map<*, *>
    require(release["tag_name"] == version)
    if (release["draft"] == true) return MissingArchive.UNPUBLISHED
    require(release["draft"] == false)
    val assets = (release["assets"] as List<*>).map { it as Map<*, *> }
    val required = mapOf("publication-fingerprints.tsv" to MissingArchive.MISSING_MANIFEST, "publication-versions.tsv" to MissingArchive.MISSING_VERSIONS)
    for (name in required.keys) {
        val matches = assets.filter { it["name"] == name }
        if (matches.isEmpty()) continue
        val asset = matches.single()
        val file = directory.resolve(name)
        require(file.isFile && file.length() == (asset["size"] as Number).toLong()) { "Incomplete transfer of $name" }
        val digest = asset["digest"] as? String
        require(digest == null || digest == "sha256:${file.digest()}") { "Digest mismatch for $name" }
    }
    return required.entries.firstOrNull { (name, _) -> assets.none { it["name"] == name } }?.value
}
