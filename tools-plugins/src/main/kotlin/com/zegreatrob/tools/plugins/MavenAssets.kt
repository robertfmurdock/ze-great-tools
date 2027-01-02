package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.VerifiedMavenGeneration
import com.zegreatrob.tools.archive.writeMavenArchive
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.util.zip.ZipFile

@DisableCachingByDefault(because = "Packages signed release files for this deployment")
abstract class PrepareMavenArchive : DefaultTask() {
    @get:Internal abstract val generation: Property<VerifiedMavenGeneration>

    init {
        outputs.upToDateWhen { false }
    }

    @get:Input abstract val revision: Property<String>

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val repository: DirectoryProperty

    @get:OutputFile abstract val archive: RegularFileProperty

    @TaskAction
    fun prepare() {
        val target = archive.get().asFile
        generation.get().writeMavenArchive(repository.get().asFile, revision.get(), target)
        logger.lifecycle("Verified signed Maven archive (${target.length()} bytes)")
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
        require(header == "Central-v1\t$version\t$sha") { "Wrong source revision for $version" }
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
