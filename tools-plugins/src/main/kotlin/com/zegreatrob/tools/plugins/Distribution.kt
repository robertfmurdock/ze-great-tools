package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.jvm.tasks.Jar
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.util.Base64

private const val RECORD = "publication-versions.tsv"
private const val INVENTORY = "publication-fingerprints.tsv"
private const val LISTING = "release.json"
private const val ARCHIVE = "central.zip"
private val npmPackages = mapOf("tagger" to "tagger-cli-js.tgz", "digger" to "digger-cli-js.tgz", "work-cards" to "work-cards-js.tgz")

private fun dashboard(version: String) = "dashboard-test-summary-$version.jar"

enum class Destination { Central, Portal, Dashboard, Npm }

internal fun PublicationVersions.assetsFor(channel: Destination) = when (channel) {
    Destination.Central -> if (hasCentral()) listOf(ARCHIVE) else emptyList()
    Destination.Portal -> listOf(INVENTORY) + if (selectedPlugins().isEmpty()) emptyList() else listOf(ARCHIVE)
    Destination.Dashboard -> listOf(dashboard(release))
    Destination.Npm -> npmPackages.values.toList()
}

private fun PublicationVersions.selectedPlugins() = entries.filter { (publication, version) ->
    publication.channel == Channel.Portal && publication != dashboard && version?.number == release
}.keys.map { it.name }.toSet()

internal fun <T> portalPublishers(selected: Set<String>, tasks: Map<String, T>): List<T> {
    val missing = selected - tasks.keys
    require(missing.isEmpty()) { "Missing Portal publishers: $missing" }
    return selected.map(tasks::getValue)
}

fun Project.registerStage(target: Destination, directory: File) = tasks.register("stage$target", StageDistribution::class.java) {
    group = "publishing"
    description = "Verify and download $target assets from the published GitHub release"
    candidate.set(this@registerStage.version.toString())
    checkout.set(providers.exec { commandLine("git", "rev-parse", "HEAD") }.standardOutput.asText.map(String::trim))
    channel.set(target)
    destination.set(directory.resolve(target.name))
    outputs.upToDateWhen { false }
}

@DisableCachingByDefault(because = "Retrieves the tagged release for distribution")
abstract class StageDistribution : DefaultTask() {
    @get:Input abstract val candidate: Property<String>

    @get:Input abstract val channel: Property<Destination>

    @get:Input abstract val checkout: Property<String>

    @get:OutputDirectory abstract val destination: DirectoryProperty

    @TaskAction
    fun stage() {
        val version = candidate.get()
        val directory = destination.get().asFile
        directory.mkdirs()
        val listing = directory.resolve(LISTING)
        java.nio.file.Files.deleteIfExists(listing.toPath())
        val release = PublishedRelease(version)
        require(release.sha == checkout.get()) { "Check out tag $version before distributing" }
        val record = release.download(RECORD, directory.resolve(RECORD))
        val versions = requireNotNull(readVersions(version, record.readText()))
        versions.assetsFor(channel.get()).forEach { release.download(it, directory.resolve(it)) }
        listing.writeText(release.listing)
        logger.lifecycle("Verified GitHub release $version at ${release.sha}")
    }
}

private fun PublicationVersions.hasCentral() = entries.any { (publication, version) ->
    publication.channel == Channel.Central && version?.number == release
}

internal class StagedRelease(private val directory: File, val version: String) {
    private val listing = directory.resolve(LISTING).readText()
    val versions = requireNotNull(readVersions(version, file(RECORD).readText()))

    fun file(name: String): File {
        val file = directory.resolve(name)
        require(releaseAsset(listing, version, name).digest == "sha256:${file.digest()}") { "Changed $name. Stage this channel again." }
        return file
    }

    fun central(temp: File): MavenArchive? {
        if (!versions.hasCentral()) return null
        val archive = readArchive(version, file(ARCHIVE), temp)
        val central = versions.entries.filterKeys { it.channel == Channel.Central }.mapKeys { it.key.name }
        require(archive.versions == central.mapValues { it.value?.number }) { "Archive differs from published version record" }
        return archive
    }
}

fun Project.configurePortalDistribution(directory: File) {
    val release = StagedRelease(directory, version.toString())
    val inventory = publicationFiles(release.file(INVENTORY), release.version)
    if (release.versions.hasCentral()) {
        inventory.groupBy { it.project }.forEach { (path, files) ->
            project(path).version = files.map {
                requireNotNull(release.versions.entries[Publication(Channel.Central, it.coordinate)]).number
            }.distinct().single()
        }
    }
    tasks.register("distributePortal") {
        group = "publishing"
        description = "Publish selected Tools plugins from the tagged checkout"
        dependsOn(
            provider {
                val publishers = getTasksByName("publishPlugins", true).associateBy { task ->
                    task.project.extensions.getByType(GradlePluginDevelopmentExtension::class.java).plugins.single().id
                }
                portalPublishers(release.versions.selectedPlugins(), publishers)
            },
        )
    }
    subprojects {
        val jars = tasks.withType(Jar::class.java).matching { it.name == "jar" }.elements.map { it.single().archiveFile.get().asFile }
        val owner = path
        tasks.matching { it.name == "publishPlugins" }.configureEach {
            doFirst {
                val archive = requireNotNull(release.central(temporaryDir))
                val binary = archive.rows.single { it.project == owner && it.extension == "jar" && it.role.last().isEmpty() }
                require(binary.version == release.version && binary.digest == jars.get().digest()) { "Portal binary differs from release for $owner" }
            }
        }
    }
}

@DisableCachingByDefault(because = "Publishes missing npm archives from a verified release")
abstract class DistributeNpm : DefaultTask() {
    @get:Input abstract val candidate: Property<String>

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val staged: DirectoryProperty

    @TaskAction
    fun distribute() {
        val version = candidate.get()
        val release = StagedRelease(staged.get().asFile, version)
        val client = HttpClient.newHttpClient()
        val missing = npmPackages.mapNotNull { (command, name) ->
            val file = release.file(name)
            val uri = URI("https://registry.npmjs.org/@continuous-excellence%2F$command/$version")
            val request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(60)).build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            when (response.statusCode()) {
                404 -> file

                200 -> {
                    val dist = (JsonSlurper().parseText(response.body()) as Map<*, *>)["dist"] as Map<*, *>
                    val hash = MessageDigest.getInstance("SHA-512").digest(file.readBytes())
                    require(dist["integrity"] == "sha512-${Base64.getEncoder().encodeToString(hash)}") { "Conflicting npm package $command@$version" }
                    null
                }

                else -> error("Uncertain npm status for $command@$version")
            }
        }
        missing.forEach { file ->
            val command = ProcessBuilder("npm", "publish", file.absolutePath, "--access", "public", "--provenance", "--registry=https://registry.npmjs.org")
            check(command.inheritIO().startDistributionProcess().waitFor() == 0) { "npm publication failed for ${file.name}" }
        }
    }
}

internal fun ProcessBuilder.startDistributionProcess(): Process {
    environment().remove("SONATYPE_USERNAME")
    environment().remove("SONATYPE_PASSWORD")
    return start()
}

fun verifyUploadedAssets(version: String, files: Set<File>) {
    require(stable.matches(version))
    val versions = requireNotNull(readVersions(version, files.single { it.name == RECORD }.readText()))
    require(versions.hasCentral() == files.any { it.name == ARCHIVE }) { "Central payload differs from release plan" }
    val query = """.[] | select(.tag_name == "$version") | .assets | @json"""
    val listing = gh("api", "--paginate", "repos/$REPO/releases?per_page=100", "--jq", query)
    val assets = JsonSlurper().parseText(listing.lines().filter(String::isNotBlank).single()) as List<*>
    val hashes = assets.map { it as Map<*, *> }.associate { it["name"] to it["digest"] }
    require(hashes == files.associate { it.name to "sha256:${it.digest()}" }) {
        "GitHub assets differ from local release $version. Inspect the draft before publishing."
    }
}
