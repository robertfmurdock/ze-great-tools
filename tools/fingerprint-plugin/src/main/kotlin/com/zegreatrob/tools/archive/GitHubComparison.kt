package com.zegreatrob.tools.archive

import com.zegreatrob.tools.archive.internal.markerId
import com.zegreatrob.tools.archive.internal.publicationFiles
import com.zegreatrob.tools.archive.internal.readVersions
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.Incubating
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.TaskProvider
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption.CREATE_NEW

/**
 * A trusted previous tag and peeled commit, with files staged by compareRelease --github
 * --reports=all --stage-asset=publication-versions.tsv in a fresh directory.
 * Requires the Tools Central-v1 archive format. A plugin marker must name one implementation
 * in the same project and deployment. The reader checks file and signature digests, not PGP trust.
 * Set [legacy] only for a known missing manifest or version record on a published release.
 * For a confirmed first release use ArchiveEvidence.firstRelease() through the callback instead.
 */
@Incubating
class GitHubComparison(
    internal val repository: String,
    internal val tag: String,
    internal val commit: String,
    internal val directory: File,
    internal val legacy: MissingArchive? = null,
) {
    init {
        require(repository.matches(Regex("[A-Za-z0-9_-]+/[A-Za-z0-9_-][A-Za-z0-9_.-]*")))
        require(stable.matches(tag) && commit.matches(revision))
        require(legacy != MissingArchive.UNPUBLISHED)
    }

    internal val listing = directory.resolve("release.json")
}

/**
 * Plan from published GitHub releases with read-only gh access to contents and commit statuses.
 * The comparison directory must survive through approval. Leave release.json to this reader.
 * No credentials or remote writes are configured.
 *
 *     archivePublication(policy, sources, github = GitHubComparison(repository, tag, commit, directory))
 */
@Incubating
fun Project.archivePublication(
    policy: ArchivePublication,
    sources: FileCollection,
    github: GitHubComparison,
    accompanyingFiles: FileCollection = files(),
    independentVersion: ((String, String?, File) -> String)? = null,
): TaskProvider<Task> = archivePublication(
    policy,
    sources,
    { github.read(policy) },
    files(github.listing, accompanyingFiles),
    independentVersion,
)

private val revision = Regex("[0-9a-f]{40}")
private const val MANIFEST = "publication-fingerprints.tsv"
private const val RECORD = "publication-versions.tsv"

internal fun GitHubComparison.read(policy: ArchivePublication, request: (String, File?) -> String = ::githubGet): ArchiveEvidence {
    val releases = mutableMapOf<String, Release>()
    fun get(path: String, target: File? = null) = request("repos/$repository/$path", target)
    fun release(version: String) = releases.getOrPut(version) {
        val sha = resolveCommit(version) { get(it) }
        if (version == tag) require(sha == commit) { "Tag $tag no longer points to $commit" }
        publishedRelease(version, sha) { get(it) }
    }

    val previous = release(tag)
    previous.verifyStaged(directory, legacy)
    val evidence = if (legacy != null) {
        ArchiveEvidence.missing(tag, legacy)
    } else {
        publishedEvidence(policy, ::release, ::get)
    }
    val listingText = "[${previous.json()}]"
    if (listing.exists()) {
        require(listing.readText() == listingText) { "Changed GitHub release listing for $tag" }
    } else {
        Files.writeString(listing.toPath(), listingText, CREATE_NEW)
    }
    return evidence.boundTo(repository, releases.toSortedMap().values.map { it.json() })
}

private fun GitHubComparison.publishedEvidence(
    policy: ArchivePublication,
    release: (String) -> Release,
    get: (String, File?) -> String,
): ArchiveEvidence {
    val record = directory.resolve(RECORD).readText()
    val versions = requireNotNull(readVersions(tag, record)) { "Invalid version record for $tag" }
    val entries = versions.entries.filterKeys { it.channel != Channel.Portal || it.name != policy.independentPlugin }
    val central = entries.filterKeys { it.channel == Channel.Central }.mapKeys { it.key.name }
    val plugins = entries.filterKeys { it.channel == Channel.Portal }.mapKeys { it.key.name }
    require(central.isNotEmpty() && plugins == central.keys.mapNotNull { name -> markerId(name)?.let { it to central[name] } }.toMap())
    val assignments = central.mapValues { (_, value) ->
        val version = requireNotNull(value) { "Unknown publication origin" }
        require(version.origin == version.number && stable.matches(version.origin) && !newer(version.origin, tag))
        version.origin
    }
    val expected = policy.publicationFiles(directory.resolve(MANIFEST), tag).groupBy { it.coordinate }
    require(expected.keys == assignments.keys) { "Comparison and version record differ at $tag" }
    val pages = mutableMapOf<String, String>()
    val history = assignments.values.distinct().associateWith { origin ->
        val source = release(origin)
        val zip = source.centralArchive(directory) { path, file -> get(path, file) }
        val deployed = policy.verifyCentral(zip, origin, source.sha, assignments).groupBy { it.coordinate }
        assignments.filterValues { it == origin }.keys.forEach { name ->
            require(deployed.getValue(name).map { it.role }.toSet() == expected.getValue(name).map { it.role }.toSet()) {
                "Archive files differ from comparison for $name"
            }
        }
        githubStatuses(origin, pages.getOrPut(source.sha) { get("commits/${source.sha}/statuses?per_page=100", null) })
    }
    val deliveries = entries.map { (publication, value) ->
        val origin = requireNotNull(value).origin
        val state = history.getValue(origin).getValue(publication.channel)[publication.name]
        ArchiveDelivery(origin, publication.channel, publication.name, state)
    }
    return ArchiveEvidence.published(tag, directory.resolve(MANIFEST).readText(), record, deliveries)
}

private fun Release.centralArchive(directory: File, download: (String, File) -> Unit): File {
    val asset = assets.getValue("central.zip")
    val zip = directory.resolve("central-$version-${asset.id}.zip")
    return asset.download(zip, download)
}

internal fun Asset.download(zip: File, download: (String, File) -> Unit): File {
    if (!zip.exists()) {
        val part = Files.createTempFile(zip.parentFile.toPath(), "download-", ".part").toFile()
        try {
            download("releases/assets/$id", part)
            verify(part)
            Files.move(part.toPath(), zip.toPath())
        } finally {
            part.delete()
        }
    } else {
        verify(zip)
    }
    return zip
}

internal fun resolveCommit(version: String, get: (String) -> String): String {
    fun target(path: String) = (JsonSlurper().parseText(get(path)) as Map<*, *>)["object"] as Map<*, *>
    var ref = target("git/ref/tags/$version")
    val visited = mutableSetOf<String>()
    while (true) {
        val sha = ref["sha"] as String
        require(revision.matches(sha) && visited.add(sha))
        when (ref["type"]) {
            "commit" -> return sha
            "tag" -> ref = target("git/tags/$sha")
            else -> error("Expected a commit for tag $version")
        }
    }
}

internal class Asset(val name: String, val id: Long, val size: Long, val digest: String?) {
    fun verify(file: File) {
        require(file.isFile && file.length() == size && digest == "sha256:${file.digest()}") { "Incomplete or corrupt $name" }
    }
}

internal class Release(val version: String, val sha: String, val id: Long, val assets: Map<String, Asset>, val immutableStable: Boolean) {
    fun json(): String = JsonOutput.toJson(
        mapOf(
            "tag_name" to version,
            "commit" to sha,
            "id" to id,
            "draft" to false,
            "assets" to assets.values.map { mapOf("name" to it.name, "id" to it.id, "state" to "uploaded", "size" to it.size, "digest" to it.digest) },
        ),
    )

    fun verifyStaged(directory: File, legacy: MissingArchive?) {
        val absent = when (legacy) {
            MissingArchive.MISSING_MANIFEST -> MANIFEST
            MissingArchive.MISSING_VERSIONS -> RECORD
            else -> null
        }
        if (absent != null) require(absent !in assets && !directory.resolve(absent).exists()) { "Unexpected $absent" }
        listOf("aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log", "project-fingerprints.tsv", MANIFEST, RECORD)
            .filter { it != absent }.forEach { name ->
                val file = directory.resolve(name)
                requireNotNull(assets[name]) { "Missing $name at $version" }.verify(file)
            }
    }
}

internal fun publishedRelease(version: String, sha: String, get: (String) -> String): Release {
    val release = JsonSlurper().parseText(get("releases/tags/$version")) as Map<*, *>
    require(release["tag_name"] == version && release["draft"] == false) { "Expected published release $version" }
    val id = release.id()
    val pages = JsonSlurper().parseText(get("releases/$id/assets?per_page=100")) as List<*>
    require(pages.isNotEmpty())
    val assets = pages.flatMap { it as List<*> }.map {
        val row = it as Map<*, *>
        require(row["state"] == "uploaded")
        Asset(row["name"] as String, row.id(), row["size"].toString().toLong(), row["digest"] as String?)
    }
    val byName = assets.associateBy { it.name }.toSortedMap()
    require(byName.size == assets.size && assets.map { it.id }.distinct().size == assets.size) { "Duplicate assets at $version" }
    val immutableStable = release["immutable"] == true && release["prerelease"] == false && !(release["published_at"] as? String).isNullOrBlank()
    return Release(version, sha, id, byName, immutableStable)
}

private fun Map<*, *>.id() = get("id").toString().toLong().also { require(it > 0) }

internal fun githubGet(path: String, target: File?): String {
    val gh = System.getenv("PATH").orEmpty().split(File.pathSeparator)
        .map { File(it, "gh") }.firstOrNull { it.isAbsolute && it.canExecute() } ?: error("Install gh to read GitHub releases")
    val command = ProcessBuilder(gh.path, "api", "--hostname", "github.com", path).redirectError(ProcessBuilder.Redirect.INHERIT)
    command.environment().keys.removeAll {
        it.startsWith("SONATYPE_") || it.startsWith("GRADLE_PUBLISH_") || it.startsWith("ORG_GRADLE_PROJECT_signing")
    }
    if (path.endsWith("?per_page=100")) command.command().addAll(listOf("--paginate", "--slurp"))
    if (target != null) {
        command.command().addAll(listOf("-H", "Accept: application/octet-stream"))
        command.redirectOutput(target)
    }
    val process = command.start()
    return try {
        val result = process.inputStream.bufferedReader().use { it.readText() }
        check(process.waitFor() == 0) { "Incomplete GitHub response for $path" }
        result
    } finally {
        if (process.isAlive) process.destroyForcibly()
    }
}
