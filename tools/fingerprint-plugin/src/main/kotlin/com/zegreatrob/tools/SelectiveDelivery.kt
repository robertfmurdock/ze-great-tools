package com.zegreatrob.tools

import org.gradle.StartParameter
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension
import java.io.File
import java.nio.file.Files

internal fun StartParameter.deliveryPolicy() = projectProperties["selectiveDelivery"]?.also {
    require(it == "approved" || it == "paused") { "Expected selectiveDelivery=approved or paused" }
}

private fun Task.completedRelease() = state.executed && !state.skipped && state.failure == null

internal fun Project.blockUnplannedDelivery() {
    allprojects { producer ->
        producer.tasks.withType(PublishToMavenRepository::class.java).configureEach { it.onlyIf { false } }
        producer.tasks.named { it == "publishPlugins" }.configureEach { it.onlyIf { false } }
    }
}

internal fun Project.guardDelivery(staging: StagingPlan, repository: File, policy: String) {
    val destinations = staging.records.resolve("destinations.tsv").readLines().associate {
        it.substringBefore('\t') to File(it.substringAfter('\t')).canonicalFile
    }
    val maven = destinations.minus(PORTAL).values
    val parent = requireNotNull(gradle.parent)
    val release = lazy { parent.rootProject.tasks.named("release") }
    fun approved() = policy == "approved" && release.value.get().completedRelease()
    allprojects { producer ->
        val local = staging.plan.filterValues { it.owner.build == buildTreePath && it.owner.project == producer.path }
        val uploads = producer.tasks.withType(PublishToMavenRepository::class.java).named { !it.endsWith("ToSelectiveRepository") }
        uploads.configureEach { task ->
            task.dependsOn(release.value)
            task.onlyIf {
                val actual = task.publication
                val id = Coordinate(actual.groupId, actual.artifactId)
                val decision = local[id]
                if (!approved() || decision?.action != PublicationAction.ADVANCE) return@onlyIf false
                require(decision.owner.publication == actual.name && decision.version == actual.version)
                val url = task.repository.url
                url.scheme == "file" && File(url).canonicalFile in maven &&
                    staging.needsDelivery(listOf(id), repository, File(url))
            }
        }
        producer.tasks.named { it == "publishPlugins" }.configureEach { task ->
            val projectPath = producer.path
            val declarations = producer.extensions.findByType(GradlePluginDevelopmentExtension::class.java)
            task.dependsOn(release.value)
            task.mustRunAfter(uploads)
            task.onlyIf {
                val plugins = local.filter { (id, assignment) -> id.isMarker() || assignment.owner.publication == "pluginMaven" }
                if (!approved() || plugins.keys.none { it.isMarker() } || plugins.values.none { it.action == PublicationAction.ADVANCE }) return@onlyIf false
                val markers = plugins.keys.filter { it.isMarker() }.map { it.group }.sorted()
                require(
                    markers == declarations?.plugins?.map { it.id }?.sorted() && plugins.size == markers.size + 1 &&
                        plugins.values.all { it.action == PublicationAction.ADVANCE },
                ) { "Portal declarations differ from selected publications in $projectPath" }
                maven.forEach { require(!staging.needsDelivery(plugins.keys, repository, it)) { "Missing plugin Maven delivery at $it" } }
                staging.needsDelivery(plugins.keys, repository, destinations.getValue(PORTAL))
            }
        }
    }
}

private fun StagingPlan.needsDelivery(ids: Collection<Coordinate>, repository: File, root: File): Boolean {
    val missing = ids.map { id ->
        val version = versions.getValue(id)
        val target = root.mavenDirectory(id, version)
        require(target.canonicalFile.startsWith(root.canonicalFile))
        if (!target.exists()) return@map true
        inventory.getValue(id).files.keys.forEach { role ->
            val source = repository.mavenDirectory(id, version).requireArtifact(id, version, role)
            root.checkDelivery(source.relativeTo(repository).invariantSeparatorsPath, source.fileDigest(), "$root for $id:$version ($role)")
        }
        false
    }
    return requireNotNull(missing.distinct().singleOrNull()) { "Partial plugin delivery at $root" }
}

internal fun Project.configureDelivery(records: File, repository: File, destinations: Map<String, File>, policy: String) {
    blockUnplannedDelivery()
    val proof = records.resolve("delivery.tsv")
    Files.deleteIfExists(proof.toPath())
    val record = records.resolve("release.record")
    require((destinations.values + repository).map { it.canonicalFile }.distinct().size == destinations.size + 1) { "Use separate staging and delivery repositories" }
    require(PORTAL in destinations || record.readReleaseRecord().assignments.keys.none { it.isMarker() }) { "Missing Plugin Portal destination" }
    val candidate = version.toString()
    tasks.named { it == "release" }.configureEach { task ->
        task.doLast { require(record.readReleaseRecord().candidate == candidate) }
    }
    tasks.named { it == "publish" }.configureEach { task ->
        val release = tasks.named("release")
        task.dependsOn(release)
        task.onlyIf { policy == "approved" && release.get().completedRelease() }
        task.doLast { record.recordDelivery(repository, destinations) }
    }
    tasks.named { it in setOf("validateGithubReleaseAssets", "githubReleaseUpload", "githubReleasePublish") }.configureEach { task ->
        task.dependsOn("publish")
        task.onlyIf { policy == "approved" && proof.isFile }
    }
}
