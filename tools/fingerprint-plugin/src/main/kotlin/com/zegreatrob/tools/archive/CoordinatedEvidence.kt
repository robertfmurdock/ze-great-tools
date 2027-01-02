package com.zegreatrob.tools.archive

import com.zegreatrob.tools.Coordinate
import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.PublicationAction
import com.zegreatrob.tools.isMarker
import com.zegreatrob.tools.parseManifest
import java.io.File

private const val SELECTIVE = "publications.zip"
private const val UNIFORM = "publication-fingerprints.tsv"

internal class CoordinatedApproval(
    private val github: GitHubComparison,
    private val producers: Set<String>,
    private val uniformManifestSha256: String?,
    private val records: File,
) {
    private val planned = records.resolve("github-plan")
    private val staged = records.resolve("github-stage")
    private val archive = records.resolveSibling(SELECTIVE)
    private val repository = github.directory.resolve("repository")

    fun plan(candidate: String, request: (String, File?) -> String = ::githubGet) {
        require(stable.matches(candidate) && newer(candidate, github.tag)) { "Expected a new stable version after ${github.tag}" }
        records.mkdirs()
        planned.writeText("$candidate\n" + github.coordinatedEvidence(producers, uniformManifestSha256, request).identity)
    }

    fun stage(candidate: String, request: (String, File?) -> String = ::githubGet) {
        val previous = verify(candidate, request)
        val digest = previous.writeSelectiveArchive(records, repository, archive)
        staged.writeText(receipt(digest))
    }

    fun approve(candidate: String, request: (String, File?) -> String = ::githubGet) {
        val digest = archive.takeIf { it.isFile }?.digest()
        require(digest != null && staged.isFile && staged.readText() == receipt(digest)) { "Restore the staged plan before tagging $candidate" }
        verify(candidate, request)
        readSelectiveArchive(archive, candidate, digest).requiredPublications(repository)
    }

    // Tagger can succeed after a warning or skip pushing a matching local tag.
    fun verifyTag(candidate: String, revision: String) {
        val remote = resolveCommit(candidate) { githubGet("repos/${github.repository}/$it", null) }
        require(remote == revision) { "GitHub tag $candidate differs from the approved revision $revision" }
    }

    private fun receipt(sha: String) = listOf(planned, records.resolve("staging.txt"), records.resolve("release.record"))
        .joinToString("\n", postfix = "\n$sha") { it.digest() }

    private fun verify(candidate: String, request: (String, File?) -> String): SelectiveArchive {
        val evidence = github.coordinatedEvidence(producers, uniformManifestSha256, request)
        require(planned.readText() == "$candidate\n" + evidence.identity) { "GitHub evidence changed since planning. Repeat planSelectivePublication." }
        return evidence.archive
    }
}

internal class CoordinatedEvidence(val archive: SelectiveArchive, val identity: String)

internal fun GitHubComparison.coordinatedEvidence(
    producers: Set<String>,
    uniformManifestSha256: String?,
    request: (String, File?) -> String = ::githubGet,
): CoordinatedEvidence {
    require(legacy == null) { "Coordinated publication requires an immutable $SELECTIVE" }
    val releases = mutableMapOf<String, Release>()
    val archives = mutableMapOf<String, SelectiveArchive>()
    val statuses = mutableMapOf<String, String>()
    fun get(path: String) = request("repos/$repository/$path", null)
    fun release(version: String) = releases.getOrPut(version) {
        val sha = resolveCommit(version, ::get)
        if (version == tag) require(sha == commit) { "Tag $tag no longer points to $commit" }
        publishedRelease(version, sha, ::get).also { require(it.immutableStable) { "Expected immutable stable release $version" } }
    }
    fun fetch(source: Release, asset: Asset): File {
        val name = if (source.version == tag) asset.name else "${source.version}-${asset.id}-${asset.name}"
        return asset.download(directory.resolve(name)) { path, file -> request("repos/$repository/$path", file) }
    }
    fun archive(source: Release) = archives.getOrPut(source.version) {
        val asset = requireNotNull(source.assets[SELECTIVE]) { "Missing $SELECTIVE at ${source.version}" }
        readSelectiveArchive(fetch(source, asset), source.version, requireNotNull(asset.digest).removePrefix("sha256:"))
    }

    val previous = archive(release(tag))
    val paths = previous.record.archivePaths().entries.groupBy { it.value.id }
    require(previous.record.inventories.keys == producers) { "Expected all Maven producers ${previous.record.inventories.keys}" }
    require(directory.resolve("release.record").digest() == previous.recordDigest) { "Restore release.record from $tag" }
    previous.digests.forEach { (path, expected) ->
        val file = directory.resolve("repository/$path")
        val signature = File("$file.asc")
        require(file.isFile && file.digest() == expected && signature.isFile && signature.digest() == previous.signatures[path]) {
            "Restore signed $path from $tag"
        }
    }
    previous.record.assignments.keys.groupBy { previous.record.assignments.getValue(it).version }.forEach { (version, ids) ->
        val source = release(version)
        val uniform = SELECTIVE !in source.assets
        if (uniform) {
            val asset = source.assets[UNIFORM]
            require(asset != null && uniformManifestSha256 != null && asset.digest == "sha256:$uniformManifestSha256") {
                "Missing $SELECTIVE or reviewed uniform report at $version"
            }
            val report = parseManifest(fetch(source, asset).readLines(), UNIFORM)
            require(report.version == version && report.publications.values.all { it.version == version })
            ids.forEach { id ->
                val row = report.publications.getValue(id)
                val digests = paths.getValue(id).associate { (path, file) -> file.role to previous.digests.getValue(path) }
                require(row.owner == previous.record.assignments.getValue(id).owner && row.files.mapValues { it.value.digest } == digests) {
                    "Uniform report differs for $id:$version"
                }
            }
        } else {
            val origin = archive(source)
            ids.forEach { id -> previous.verifyOrigin(id, origin, paths.getValue(id).map { it.key }) }
        }
        val pages = statuses.getOrPut(source.sha) { get("commits/${source.sha}/statuses?per_page=100") }
        val states = selectiveStatuses(version, pages)
        require(states.keys.none { it.startsWith("Central/") }) { "Unexpected per-item Central history for $version" }
        require("Portal" !in states) { "Unexpected aggregate Portal history for $version" }
        ids.forEach { id ->
            if (!uniform || "Central" in states) states["Central"].requireDelivered("Central", id, version)
            val marker = "Portal/${id.group}"
            if (id.isMarker() && (!uniform || marker in states)) states[marker].requireDelivered("Portal", id, version)
        }
    }
    return CoordinatedEvidence(previous, repository + "\n" + releases.toSortedMap().values.joinToString("\n") { it.json() })
}

private fun SelectiveArchive.roles(id: Coordinate) = record.inventories
    .getValue(record.assignments.getValue(id).owner.build.removePrefix(":")).publications.getValue(id).files.keys

private fun SelectiveArchive.verifyOrigin(id: Coordinate, origin: SelectiveArchive, paths: List<String>) {
    val assigned = record.assignments.getValue(id)
    val original = origin.record.assignments.getValue(id)
    require(original.action == PublicationAction.ADVANCE && assigned.owner == original.owner && roles(id) == origin.roles(id)) {
        "Missing original deployment of $id:${assigned.version}"
    }
    paths.forEach { path ->
        require(digests[path] == origin.digests[path] && signatures[path] == origin.signatures[path]) {
            "Retained $path differs from original deployment"
        }
    }
}

private fun DeliveryState?.requireDelivered(channel: String, id: Coordinate, version: String) {
    require(this == DeliveryState.SUCCESS) { "${this ?: "Missing"} $channel delivery of $id:$version. Verify the original distribution." }
}
