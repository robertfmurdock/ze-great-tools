package com.zegreatrob.tools

import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.time.Duration

internal data class PortalProject(val build: String, val project: String, val ids: List<String>, val implementation: Coordinate, val version: String)

internal fun Map<Coordinate, Assignment>.selectedPortalProjects(): List<PortalProject> {
    val plugins = filter { (id, assignment) -> id.isMarker() || assignment.owner.publication == "pluginMaven" }
    return plugins.entries.groupBy { it.value.owner.build to it.value.owner.project }.toList()
        .sortedBy { it.first.toString() }
        .filter { (_, entries) -> entries.any { it.key.isMarker() } && entries.any { it.value.action == PublicationAction.ADVANCE } }
        .map { (owner, entries) ->
            val ids = entries.filter { it.key.isMarker() }.map { it.key.group }.sorted()
            require(entries.size == ids.size + 1 && entries.all { it.value.action == PublicationAction.ADVANCE }) { "Incomplete Portal group $owner" }
            val candidate = entries.map { it.value.version }.distinct().single()
            PortalProject(owner.first, owner.second, ids, entries.single { !it.key.isMarker() }.key, candidate)
        }
}

internal fun Map<Coordinate, Assignment>.portalGroups(central: CentralDelivery) = selectedPortalProjects().mapIndexed { index, target ->
    PortalGroup(target, central.journal.resolve(target.version).resolve("portal-$index"), requireNotNull(central.portal))
}

internal class PortalGroup(val target: PortalProject, private val directory: File, private val port: Int) {
    private val identity = with(target) { "test 127.0.0.1:$port $build $project $version ${ids.joinToString(",")}" }
    private val attempt = PortalAttempt(directory, identity)
    private val client by lazy { HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build() }

    private fun paths(): List<String> {
        val saved = directory.parentFile
        val release = saved.resolve("release.record").readReleaseRecord()
        val owners = release.assignments.filterKeys { it == target.implementation || (it.isMarker() && it.group in target.ids) }.values.map { it.owner }
        return release.payloads(saved.resolve("stage")).filterValues {
            it.owner in owners
        }.keys.sorted().flatMap { listOf(it, "$it.asc") }
    }

    private fun read(path: String): ByteArray? {
        val request = HttpRequest.newBuilder(URI("http://127.0.0.1:$port/m2/$path")).timeout(Duration.ofSeconds(10)).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
        return when (response.statusCode()) {
            200 -> response.body()
            404 -> null
            else -> error("Inspect Portal $identity at $directory, $path returned ${response.statusCode()}")
        }
    }

    fun begin() = attempt.begin { paths().firstOrNull { read(it) != null } }

    fun accepted() = attempt.accepted()

    fun download(snapshot: File, repository: File, ring: File) {
        val paths = paths()
        paths.forEach { path ->
            val bytes = read(path) ?: return@forEach
            attempt.observed(path)
            snapshot.resolve(path).apply { parentFile.mkdirs() }.writeBytes(bytes)
        }
        paths.filterNot { it.endsWith(".asc") }.forEach { path ->
            val source = repository.resolve(path)
            val marker = source.takeIf { path.endsWith(".pom") && target.ids.any { id -> source.name == "$id.gradle.plugin-${target.version}.pom" } }
            try {
                snapshot.checkDelivery(path, source.fileDigest(), "@portal for $path", ring, marker)
            } catch (failure: IllegalArgumentException) {
                throw IllegalStateException("Inspect Portal $identity at $directory, $path. Reconcile publisher history before resumeSelectivePortal. ${failure.message}", failure)
            }
        }
    }
}

internal fun Project.guardPortal(staging: StagingPlan, central: CentralDelivery, policy: String) {
    val parent = requireNotNull(gradle.parent)
    val barrier = providers.provider { parent.rootProject.tasks.named("deliverSelectiveCentral").get() }
    val groups = staging.plan.portalGroups(central)
    allprojects { producer ->
        producer.tasks.withType(PublishToMavenRepository::class.java).named { !it.endsWith("ToSelectiveRepository") }.configureEach { it.onlyIf { false } }
        val group = groups.singleOrNull { it.target.build == buildTreePath && it.target.project == producer.path }
        producer.tasks.named { it == "publishPlugins" }.configureEach { task ->
            task.dependsOn(barrier)
            val declarations = producer.extensions.findByType(GradlePluginDevelopmentExtension::class.java)
            val publishing = producer.extensions.findByType(PublishingExtension::class.java)
            task.onlyIf {
                if (policy != "approved" || !barrier.get().completedRelease() || group == null) return@onlyIf false
                require(group.target.ids == declarations?.plugins?.map { it.id }?.sorted())
                val publication = publishing?.publications?.findByName("pluginMaven") as MavenPublication
                require(Coordinate(publication.groupId, publication.artifactId) == group.target.implementation && publication.version == group.target.version) { "Portal publication differs from plan" }
                require(task.javaClass.superclass.name == "com.gradle.publish.PublishTask")
                val url = task.property("pluginPortalUrl") as Property<*>
                url.finalizeValue()
                require(url.get() == "http://127.0.0.1:${central.portal}" && System.getenv("GRADLE_PUBLISH_KEY") == "test" && System.getenv("GRADLE_PUBLISH_SECRET") == "test")
                group.begin()
            }
            task.doLast { requireNotNull(group).accepted() }
        }
    }
}

internal fun File.verifyPortal(groups: List<PortalGroup>, repository: File, destinations: Map<String, File>, ring: File) {
    val snapshot = destinations.getValue(PORTAL)
    val fresh = Files.createTempDirectory(parentFile.toPath(), "portal").toFile()
    try {
        groups.forEach { it.download(fresh, repository, ring) }
        fresh.walkTopDown().filter { it.isFile }.forEach { file ->
            val target = snapshot.resolve(file.relativeTo(fresh))
            require(target.canonicalFile == snapshot.canonicalFile.resolve(file.relativeTo(fresh)))
            file.copyTo(target, overwrite = true)
        }
        recordDelivery(repository, destinations, ring)
    } finally {
        fresh.deleteRecursively()
    }
}
