package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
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
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Base64

// Re-evaluate the quota pause when Gradle reuses the configuration cache.
abstract class MavenReleasesPaused : ValueSource<Boolean, ValueSourceParameters.None> {
    companion object {
        val resumeOn: LocalDate = LocalDate.parse("2027-01-01")
    }

    override fun obtain() = LocalDate.now(ZoneOffset.UTC).isBefore(resumeOn)
}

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

internal fun PublicationVersions.selectedPlugins() = entries.filter { (publication, version) ->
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
    channel.set(target)
    destination.set(directory.resolve(target.name))
    outputs.upToDateWhen { false }
}

@DisableCachingByDefault(because = "Retrieves the tagged release for distribution")
abstract class StageDistribution : DefaultTask() {
    @get:Input abstract val candidate: Property<String>

    @get:Input abstract val channel: Property<Destination>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val published: ConfigurableFileCollection

    @get:OutputDirectory abstract val destination: DirectoryProperty

    @TaskAction
    fun stage() {
        stageRelease(candidate.get(), destination.get().asFile, channel.get(), if (published.isEmpty) null else published.singleFile)
    }
}

// Dashboard publishes from the build that compiles StageDistribution.
internal object StageDashboard {
    @JvmStatic
    fun main(args: Array<String>) {
        stageRelease(args[0], File(args[1]), Destination.Dashboard, args.getOrNull(2)?.let(::File))
    }
}

private fun stageRelease(version: String, directory: File, channel: Destination, published: File?) {
    directory.mkdirs()
    val listing = directory.resolve(LISTING)
    java.nio.file.Files.deleteIfExists(listing.toPath())
    val git = ProcessBuilder("git", "rev-parse", "HEAD").directory(directory).startDistributionProcess()
    val checkout = git.inputStream.bufferedReader().use { it.readText().trim() }
    check(git.waitFor() == 0) { "Cannot identify checkout for $version" }
    val release = PublishedRelease(version)
    require(release.sha == checkout) { "Check out tag $version before distributing" }
    val record = release.download(RECORD, directory.resolve(RECORD))
    if (published != null) require(record.digest() == published.digest()) { "Published versions differ from the release for $channel" }
    val versions = requireNotNull(readVersions(version, record.readText()))
    versions.assetsFor(channel).forEach { release.download(it, directory.resolve(it)) }
    listing.writeText(release.listing)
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

private data class PortalSelection(
    val versions: PublicationVersions,
    val assignments: Map<String, String>,
    val inventoryDigest: String,
)

private fun portalSelection(versions: PublicationVersions, inventory: File): PortalSelection {
    val files = publicationFiles(inventory, versions.release)
    val assignments = if (versions.hasCentral()) {
        files.groupBy { it.project }.mapValues { (_, rows) ->
            rows.map { requireNotNull(versions.entries[Publication(Channel.Central, it.coordinate)]).number }.distinct().single()
        }
    } else {
        emptyMap()
    }
    return PortalSelection(versions, assignments, inventory.digest())
}

fun Project.configurePortalDistribution(directory: File) {
    val release = StagedRelease(directory, version.toString())
    configurePortalPublishers(directory, portalSelection(release.versions, release.file(INVENTORY)), null)
}

fun Project.configurePortalDistribution(directory: File, record: File, inventory: File) {
    val candidate = version.toString()
    // Read the release inputs before project configuration, but fail only this channel if they are unavailable.
    val selection = runCatching {
        portalSelection(requireNotNull(readVersions(candidate, record.readText())) { "Invalid $record" }, inventory)
    }.getOrElse { failure ->
        tasks.register("distributePortal") {
            group = "publishing"
            description = "Report unavailable Portal release inputs"
            doLast { throw IllegalStateException("Cannot configure Portal for $candidate", failure) }
        }
        return
    }
    val stage = registerStage(Destination.Portal, directory.parentFile)
    stage.configure {
        doLast {
            val published = StagedRelease(directory, candidate)
            require(published.versions == selection.versions && published.file(INVENTORY).digest() == selection.inventoryDigest) {
                "Published Portal inputs differ from the configured release"
            }
        }
    }
    configurePortalPublishers(directory, selection, stage)
}

fun Project.configureReleasePortal(directory: File, deployment: PlannedPublication?) {
    val candidate = version.toString()
    val root = rootDir.parentFile
    val inventory = if (deployment == null) rootDir.resolve("build/$INVENTORY") else root.resolve("build/candidate/$INVENTORY")
    val stage = registerStage(Destination.Portal, directory.parentFile)
    val paused = providers.of(MavenReleasesPaused::class.java) {}
    stage.configure {
        doLast {
            val release = StagedRelease(directory, candidate)
            require(release.file(INVENTORY).digest() == inventory.digest()) {
                "Published Portal inputs differ from the release"
            }
        }
    }
    configurePortalPublishers(directory, deployment?.plugins, stage, paused)
}

private fun Project.configurePortalPublishers(directory: File, selection: PortalSelection, stage: TaskProvider<StageDistribution>?) {
    selection.assignments.forEach { (path, number) -> project(path).version = number }
    configurePortalPublishers(directory, selection.versions.selectedPlugins(), stage)
}

private fun Project.configurePortalPublishers(
    directory: File,
    selected: Set<String>?,
    stage: TaskProvider<StageDistribution>?,
    paused: Provider<Boolean> = provider { false },
) {
    val candidate = version.toString()
    val publishers by lazy {
        getTasksByName("publishPlugins", true).associateBy { task ->
            task.project.extensions.getByType(GradlePluginDevelopmentExtension::class.java).plugins.single().id
        }
    }
    val scheduled = paused.map { if (it) emptySet() else selected ?: publishers.keys }
    val staged = stage?.flatMap { it.destination }?.map { it.asFile } ?: provider { directory }
    stage?.configure {
        inputs.property("scheduledPlugins", scheduled)
        doLast {
            val expected = scheduled.get()
            val published = StagedRelease(destination.get().asFile, candidate).versions.selectedPlugins()
            require(expected == published) { "Scheduled Portal publishers $expected differ from published selection $published" }
        }
    }
    tasks.register("distributePortal") {
        group = "publishing"
        description = "Publish selected Tools plugins from the tagged checkout"
        if (stage != null) {
            dependsOn(stage)
            val output = providers.environmentVariable("GITHUB_OUTPUT")
            doLast { output.orNull?.let { File(it).appendText("Portal=success\n") } }
        }
        // Gradle must visit the returned tasks. Mapping the pause ValueSource directly loses those dependencies.
        dependsOn(provider { portalPublishers(scheduled.get(), publishers) })
    }
    subprojects {
        val owner = path
        tasks.matching { it.name == "publishPlugins" }.configureEach {
            val jar = tasks.named("jar", Jar::class.java).flatMap { it.archiveFile }
            inputs.file(jar).withPathSensitivity(PathSensitivity.NONE)
            inputs.dir(staged).withPathSensitivity(PathSensitivity.RELATIVE)
            doFirst {
                val release = StagedRelease(staged.get(), candidate)
                val archive = requireNotNull(release.central(temporaryDir))
                val binary = archive.rows.single { it.project == owner && it.extension == "jar" && it.role.last().isEmpty() }
                require(binary.version == release.version && binary.digest == jar.get().asFile.digest()) { "Portal binary differs from release for $owner" }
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

private val publisherSecrets = setOf(
    "SONATYPE_USERNAME",
    "SONATYPE_PASSWORD",
    "GRADLE_PUBLISH_KEY",
    "GRADLE_PUBLISH_SECRET",
    "ORG_GRADLE_PROJECT_signingKey",
    "ORG_GRADLE_PROJECT_signingPassword",
)

internal fun ProcessBuilder.startDistributionProcess(): Process {
    environment().keys.removeAll(publisherSecrets)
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
