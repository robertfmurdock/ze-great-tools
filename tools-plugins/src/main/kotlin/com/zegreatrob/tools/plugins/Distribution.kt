package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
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
private fun dashboard(version: String) = "dashboard-test-summary-$version.jar"

enum class Destination { Central, Portal, Dashboard, Npm }

private fun CliPlan?.packages() = npmPackages.filterKeys { this == null || it in selected }

internal fun PublicationVersions.assetsFor(channel: Destination, cli: CliPlan? = null) = when (channel) {
    Destination.Central -> if (hasCentral()) listOf(ARCHIVE) else emptyList()
    Destination.Portal -> listOf(INVENTORY) + if (selectedPlugins().isEmpty()) emptyList() else listOf(ARCHIVE)
    Destination.Dashboard -> if (dashboardVersion() == release) listOf(dashboard(release)) else emptyList()
    Destination.Npm -> cli.packages().values.toList()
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

internal object VerifyDashboard {
    @JvmStatic
    fun main(args: Array<String>) {
        val staged = StagedRelease(File(args[1]), args[0])
        val origin = staged.versions.dashboardVersion()
        if (origin == args[0]) staged.file(dashboard(origin))
        File(args[2]).writeText(origin)
    }
}

internal fun stageRelease(version: String, directory: File, channel: Destination, published: File?) {
    directory.mkdirs()
    val listing = directory.resolve(LISTING)
    java.nio.file.Files.deleteIfExists(listing.toPath())
    val release = PublishedRelease(version)
    if (channel != Destination.Npm || published != null) {
        val git = ProcessBuilder("git", "rev-parse", "HEAD").directory(directory).startDistributionProcess()
        val checkout = git.inputStream.bufferedReader().use { it.readText().trim() }
        check(git.waitFor() == 0) { "Cannot identify checkout for $version" }
        require(release.sha == checkout) { "Check out tag $version before distributing" }
    }
    val record = release.download(RECORD, directory.resolve(RECORD))
    if (published != null) require(record.digest() == published.digest()) { "Published versions differ from the release for $channel" }
    val versions = requireNotNull(readVersions(version, record.readText()))
    val cli = if (channel == Destination.Npm && release.listing.hasCliPlan()) {
        readCliPlan(version, release.download(CLI_RECORD, directory.resolve(CLI_RECORD)).readText())
    } else {
        null
    }
    versions.assetsFor(channel, cli).forEach { release.download(it, directory.resolve(it)) }
    if (channel == Destination.Dashboard) directory.resolve("dashboard-origin").writeText(versions.dashboardVersion())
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

    fun missingNpm(published: (String, String, File) -> Boolean): List<File> {
        val cli = if (listing.hasCliPlan()) readCliPlan(version, file(CLI_RECORD).readText()) else null
        return cli.packages().mapValues { file(it.value) }
            .filterNot { (name, archive) -> published(name, version, archive) }
            .values.toList()
    }

    fun required(temp: File): List<RequiredPublication> {
        if (versions.entries.filterKeys { it != dashboard }.values.all { it == null }) return emptyList()
        return requiredPublications(versions) { origin ->
            val directory = temp.resolve(origin)
            if (origin == version) requireNotNull(central(directory)) else readArchive(origin, downloadArchive(origin, temp), directory)
        }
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
    val candidate = version.toString()
    // Retry configuration needs the tagged assignments before the subprojects are evaluated.
    val selection = runCatching {
        val release = StagedRelease(directory, candidate)
        portalSelection(release.versions, release.file(INVENTORY))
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
    selection.assignments.forEach { (path, number) -> project(path).version = number }
    configurePortalPublishers(selection.versions.selectedPlugins(), stage)
}

fun Project.configureReleasePortal(directory: File, deployment: PlannedPublication) {
    val candidate = version.toString()
    val root = rootDir.parentFile
    val inventory = root.resolve("build/candidate/$INVENTORY")
    val stage = registerStage(Destination.Portal, directory.parentFile)
    stage.configure {
        doLast {
            val release = StagedRelease(directory, candidate)
            require(release.file(INVENTORY).digest() == inventory.digest()) {
                "Published Portal inputs differ from the release"
            }
        }
    }
    configurePortalPublishers(deployment.plugins, stage, fresh = true)
}

private fun Project.configurePortalPublishers(
    selected: Set<String>,
    stage: TaskProvider<StageDistribution>,
    fresh: Boolean = false,
) {
    val candidate = version.toString()
    val publishers by lazy {
        getTasksByName("publishPlugins", true).associateBy { task ->
            task.project.extensions.getByType(GradlePluginDevelopmentExtension::class.java).plugins.single().id
        }
    }
    val root = rootDir.parentFile
    val paused = providers.of(MavenReleasesPaused::class.java) {}
    val subset = providers.gradleProperty("portalSubset").orNull?.split(",")?.toSet()
    require(subset == null || (!fresh && (gradle.parent ?: gradle).startParameter.taskNames.singleOrNull() == ":tools:distributePortal"))
    val staged = stage.flatMap { it.destination }.map { it.asFile }
    val offline = gradle.startParameter.isOffline
    val due = layout.buildDirectory.file("distribution/$candidate/portal-publishers.txt")
    val prepare = tasks.register("preparePortalDistribution") {
        group = "publishing"
        description = "Check plugin selection and deliver retained plugins from their tags"
        inputs.dir(staged).withPathSensitivity(PathSensitivity.RELATIVE)
        outputs.file(due)
        outputs.upToDateWhen { false }
        doLast {
            val release = StagedRelease(staged.get(), candidate)
            val published = release.versions.selectedPlugins()
            require(selected == published) { "Published Portal selection changed" }
            val requested = subset ?: published
            require(published.containsAll(requested))
            val publishersDue = if (paused.get()) {
                if (fresh && published.isNotEmpty()) writeStatus(requireNotNull(release.central(temporaryDir)), "Portal", "deferred")
                emptySet()
            } else {
                require(!offline) { "Portal distribution requires online Gradle publishers" }
                if (subset == null) release.catchUpPortal(temporaryDir, root)
                portalDue(requested, deliveryHistory(candidate), fresh)
            }
            due.get().asFile.writeText(publishersDue.joinToString("\n"))
        }
    }
    tasks.register("distributePortal") {
        group = "publishing"
        description = "Publish selected Tools plugins from their tagged checkouts"
        dependsOn(prepare)
        dependsOn(
            provider {
                if (paused.get()) emptyList() else portalPublishers(subset ?: selected, publishers)
            },
        )
    }
    subprojects {
        val owner = path
        tasks.matching { it.name == "publishPlugins" }.configureEach {
            val id = project.extensions.getByType(GradlePluginDevelopmentExtension::class.java).plugins.single().id
            val jar = tasks.named("jar", Jar::class.java).flatMap { it.archiveFile }
            inputs.files(prepare).withPathSensitivity(PathSensitivity.NONE)
            onlyIf { id in due.get().asFile.readLines() }
            inputs.file(jar).withPathSensitivity(PathSensitivity.NONE)
            inputs.dir(staged).withPathSensitivity(PathSensitivity.RELATIVE)
            doFirst {
                val release = StagedRelease(staged.get(), candidate)
                val archive = requireNotNull(release.central(temporaryDir))
                val binary = archive.rows.single { it.project == owner && it.extension == "jar" && it.role.last().isEmpty() }
                require(binary.version == release.version && binary.digest == jar.get().asFile.digest()) { "Portal binary differs from release for $owner" }
                writeStatus(archive, "Portal/$id", "pending")
            }
            doLast {
                val archive = requireNotNull(StagedRelease(staged.get(), candidate).central(temporaryDir))
                writeStatus(archive, "Portal/$id", "success")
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
        val missing = release.missingNpm(::npmPublished)
        missing.forEach { file ->
            val command = ProcessBuilder("npm", "publish", file.absolutePath, "--access", "public", "--provenance", "--registry=https://registry.npmjs.org")
            check(command.inheritIO().startDistributionProcess().waitFor() == 0) { "npm publication failed for ${file.name}" }
        }
    }
}

internal fun npmPublished(command: String, version: String, file: File): Boolean {
    val uri = URI("https://registry.npmjs.org/@continuous-excellence%2F$command/$version")
    val request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(60)).build()
    val response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString())
    return npmPublished(command, version, file, response.statusCode(), response.body())
}

internal fun npmPublished(command: String, version: String, file: File, status: Int, body: String): Boolean {
    if (status == 404) return false
    require(status == 200) { "Uncertain npm status for $command@$version" }
    val metadata = JsonSlurper().parseText(body) as Map<*, *>
    require(metadata["name"] == "@continuous-excellence/$command" && metadata["version"] == version)
    val dist = metadata["dist"] as Map<*, *>
    val hash = MessageDigest.getInstance("SHA-512").digest(file.readBytes())
    require(dist["integrity"] == "sha512-${Base64.getEncoder().encodeToString(hash)}") { "Conflicting npm package $command@$version" }
    return true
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

internal fun PublicationVersions.releaseNotes(cli: String) = buildString {
    val origin = dashboardVersion()
    val action = if (origin == release) "selected" else "retained"
    appendLine(cli)
    appendLine("# [Dashboard $origin](https://plugins.gradle.org/plugin/${dashboard.name}/$origin) ($action)\n")
    appendLine("Origin: [tag $origin](https://github.com/$REPO/releases/tag/$origin).")
    if (origin == release) appendLine("Availability is unconfirmed until the Plugin Portal resolves this version.")
    appendLine("\n```kotlin")
    appendLine("plugins {")
    appendLine("    ${dashboard.request(origin)}")
    appendLine("}")
    appendLine("```")
}

fun verifyUploadedAssets(version: String, files: Set<File>) {
    require(stable.matches(version))
    val versions = requireNotNull(readVersions(version, files.single { it.name == RECORD }.readText()))
    require(versions.hasCentral() == files.any { it.name == ARCHIVE }) { "Central payload differs from release plan" }
    val jars = files.filter { it.name.startsWith("dashboard-test-summary-") && it.extension == "jar" }
    require(jars.map { it.name } == versions.assetsFor(Destination.Dashboard)) { "Dashboard assets differ from plan" }
    val evidence = files.filter { it.name == DASHBOARD_RECORD }
    require(evidence.size == jars.size)
    jars.singleOrNull()?.let {
        require(readDashboard(version, evidence.single()).jar == it.digest()) { "Dashboard JAR differs from candidate" }
    }
    val query = """.[] | select(.tag_name == "$version" and .draft == true) | .assets | @json"""
    val listing = gh("api", "--paginate", "repos/$REPO/releases?per_page=100", "--jq", query)
    val assets = JsonSlurper().parseText(listing.lines().filter(String::isNotBlank).single()) as List<*>
    val hashes = assets.map { it as Map<*, *> }.associate { it["name"] to it["digest"] }
    require(hashes == files.associate { it.name to "sha256:${it.digest()}" }) {
        "GitHub assets differ from local release $version. Inspect the draft before publishing."
    }
    val notes = files.single { it.name == "cli-downloads.md" }
    gh("release", "edit", version, "--repo", REPO, "--notes", versions.releaseNotes(notes.readText()))
}
