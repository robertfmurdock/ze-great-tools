package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.util.zip.ZipFile

@DisableCachingByDefault(because = "Packages signed release files for this deployment")
abstract class PrepareMavenArchive : DefaultTask() {
    @get:Input abstract val candidate: Property<String>

    @get:Input abstract val revision: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val inventory: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val repository: DirectoryProperty

    @get:OutputFile abstract val archive: RegularFileProperty

    @TaskAction
    fun prepare() {
        val version = candidate.get()
        val manifest = inventory.get().asFile
        val rows = manifest.readLines().drop(1).map { PublicationFile(it, "tools") }
        val versions = rows.associate { it.coordinate to it.version }
        publicationFiles(manifest, version, versions::get)
        val root = repository.get().asFile
        val files = rows.filter { it.version == version }.flatMap { row ->
            val path = row.mavenPath()
            listOf(path, "$path.asc").flatMap { file ->
                listOf(file) + checksums.map { file + it }.filter { root.resolve(it).isFile }
            }
        }.associateWith(root::resolve)
        require(files.isNotEmpty())
        val staged = root.walk().filter { it.isFile && it.parentFile.name == version }.map { it.relativeTo(root).path }.toSet()
        require(staged == files.keys) { "Staged files differ from recovery inventory: ${staged - files.keys}, ${files.keys - staged}" }
        val target = archive.get().asFile
        writeArchive(target, version, revision.get(), rows, files)
        val saved = readArchive(version, target, temporaryDir)
        saved.versions.filterValues { it == version }.keys.forEach(saved::references)
        logger.lifecycle("Verified ${files.size} signed publication files and sidecars in ${target.length()} bytes")
    }
}

internal const val REPO = "robertfmurdock/ze-great-tools"
private const val ASSET = "central.zip"

internal data class ReleaseAsset(val id: Long, val digest: String)

internal fun releaseAsset(listing: String, version: String, name: String): ReleaseAsset {
    val release = JsonSlurper().parseText(listing) as Map<*, *>
    require(release["tag_name"] == version && release["draft"] == false) { "Expected published GitHub release $version" }
    val assets = (release["assets"] as List<*>).map { it as Map<*, *> }
    val asset = assets.singleOrNull { it["name"] == name } ?: error("Expected one $name in GitHub release $version")
    require(asset["state"] == "uploaded")
    return ReleaseAsset((asset["id"] as Number).toLong(), asset["digest"] as String)
}

internal class PublishedRelease(val version: String) {
    init {
        require(stable.matches(version))
    }

    val sha = gh("api", "repos/$REPO/commits/$version", "--jq", ".sha").trim()
    val listing = gh("api", "repos/$REPO/releases/tags/$version")

    fun download(name: String, target: File): File {
        val asset = releaseAsset(listing, version, name)
        gh("api", "repos/$REPO/releases/assets/${asset.id}", "-H", "Accept: application/octet-stream", binaryOutput = target)
        if (name == ASSET) return verifyDownload(version, target, asset.digest, sha)
        require(asset.digest == "sha256:${target.digest()}") { "Wrong digest for $name at $version" }
        return target
    }
}

internal fun downloadArchive(version: String, directory: File) = PublishedRelease(version).download(ASSET, directory.resolve("$version.zip"))

internal fun verifyDownload(version: String, target: File, digest: String, sha: String): File {
    require(digest == "sha256:${target.digest()}") { "Check GitHub digest for central.zip at $version" }
    ZipFile(target).use { zip ->
        val header = zip.getInputStream(zip.getEntry("inventory.tsv")).bufferedReader().use { it.readLine() }
        require(header == "$FORMAT\t$version\t$sha") { "Wrong source revision for $version" }
    }
    return target
}

internal fun gh(vararg arguments: String, binaryOutput: File? = null): String {
    val command = ProcessBuilder("gh", *arguments).redirectError(ProcessBuilder.Redirect.INHERIT)
    if (binaryOutput != null) command.redirectOutput(binaryOutput)
    val process = command.startDistributionProcess()
    val output = process.inputStream.bufferedReader().use { it.readText() }
    check(process.waitFor() == 0) { "Check GitHub access and the tagged release before continuing" }
    return output
}
