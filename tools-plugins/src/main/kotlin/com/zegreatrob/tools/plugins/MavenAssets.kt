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
        val rows = manifest.readLines().drop(1).map(::PublicationFile)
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

private const val REPO = "robertfmurdock/ze-great-tools"
private const val ASSET = "central.zip"

@DisableCachingByDefault(because = "Creates and verifies a remote recovery draft")
abstract class PreserveMavenArchive : DefaultTask() {
    @get:Input abstract val candidate: Property<String>

    @get:Input abstract val revision: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val archive: RegularFileProperty

    @TaskAction
    fun preserve() {
        val version = candidate.get()
        val file = archive.get().asFile
        require(stable.matches(version) && file.name == ASSET)
        logger.lifecycle("Maven recovery $version at ${revision.get()} SHA-256 ${file.digest()}")
        require(drafts(version).isEmpty()) { "Existing maven-$version draft. Inspect the original deployment before continuing." }
        gh("release", "create", "maven-$version", file.absolutePath, "--repo", REPO, "--draft", "--target", revision.get(), "--title", "Maven recovery $version", "--notes", "Keep this recovery draft unpublished.")
        val downloaded = downloadArchive(version, temporaryDir)
        require(downloaded.digest() == file.digest()) { "GitHub recovery archive differs from local deployment" }
    }
}

private fun drafts(version: String): List<String> {
    require(stable.matches(version))
    val query = """.[] | select(.tag_name == "maven-$version" and .draft) | [.target_commitish, .assets] | @json"""
    val listing = gh("api", "--paginate", "repos/$REPO/releases?per_page=100", "--jq", query)
    return listing.lines().filter(String::isNotBlank)
}

internal fun downloadArchive(version: String, directory: File): File {
    val line = drafts(version).singleOrNull()
        ?: error("Expected one maven-$version recovery draft. Check GitHub write access and release history.")
    val (sha, assets) = JsonSlurper().parseText(line) as List<*>
    val asset = (assets as List<*>).single() as Map<*, *>
    require(asset["name"] == ASSET && asset["state"] == "uploaded")
    val target = directory.resolve("$version.zip")
    gh("api", "repos/$REPO/releases/assets/${asset["id"] as Number}", "-H", "Accept: application/octet-stream", binaryOutput = target)
    return verifyDownload(version, target, asset["digest"] as String, sha as String)
}

internal fun verifyDownload(version: String, target: File, digest: String, sha: String): File {
    require(digest == "sha256:${target.digest()}") { "Check GitHub digest for maven-$version" }
    ZipFile(target).use { zip ->
        val header = zip.getInputStream(zip.getEntry("inventory.tsv")).bufferedReader().use { it.readLine() }
        require(header == "$FORMAT\t$version\t$sha") { "Wrong source revision for $version" }
    }
    return target
}

private fun gh(vararg arguments: String, binaryOutput: File? = null): String {
    val command = ProcessBuilder("gh", *arguments).redirectError(ProcessBuilder.Redirect.INHERIT)
    if (binaryOutput != null) command.redirectOutput(binaryOutput)
    val process = command.start()
    val output = process.inputStream.bufferedReader().use { it.readText() }
    check(process.waitFor() == 0) { "Check GitHub access and recovery draft before continuing" }
    return output
}
