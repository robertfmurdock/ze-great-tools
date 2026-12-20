package com.zegreatrob.tools.plugins

import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension
import java.io.File
import java.security.MessageDigest

private const val PLAN = "publication-plan.tsv"
private const val MANIFEST = "publication-fingerprints.tsv"

class PlannedPublication internal constructor(
    private val assignment: PublicationAssignment,
    private val candidate: String,
) {
    val hasAdditions = candidate in assignment.versions.values

    fun assign(tools: Project) {
        assignment.assign(tools)
    }

    fun verifyPreflight(root: File) {
        val tools = root.resolve("tools")
        assignment.validateMetadata(tools.resolve("build/$MANIFEST"), candidate, tools)
        require(root.resolve("build/publication-versions.tsv").readText() == assignment.releaseVersions(candidate).record()) {
            "Publication record differs from plan"
        }
    }

    fun uploads(tools: Project): List<Task> = centralUploads(tools) + portalUploads(tools)

    private fun centralUploads(tools: Project): List<Task> {
        val central = tools.subprojects.flatMap { project ->
            project.tasks.withType(PublishToMavenRepository::class.java).filter { it.repository.name == "sonatype" }
        }
        val coordinates = central.map { task ->
            val publication = task.publication
            val name = "${publication.groupId}:${publication.artifactId}"
            require(assignment.versions[name] == publication.version) { "Unexpected Sonatype publication $name:${publication.version}" }
            name
        }
        require(coordinates.sorted() == assignment.versions.keys.sorted()) { "Sonatype tasks differ from plan: $coordinates" }
        return central.filter { it.publication.version == candidate }
    }

    private fun portalUploads(tools: Project): List<Task> {
        val portal = tools.getTasksByName("publishPlugins", true).associateWith { task ->
            val ids = task.project.extensions.getByType(GradlePluginDevelopmentExtension::class.java).plugins.map { it.id }
            require(ids.isNotEmpty())
            ids.forEach { id ->
                require(assignment.publications[Publication(Channel.Portal, id)] == task.project.version.toString()) { "Unexpected Portal plugin $id" }
            }
            ids
        }
        val expected = assignment.publications.keys.filter { it.channel == Channel.Portal }.map { it.name }
        require(portal.values.flatten().sorted() == expected.sorted()) { "Portal tasks differ from plan: $portal" }
        return portal.keys.filter { it.project.version.toString() == candidate }
    }
}

fun Project.plannedPublication(root: File): PlannedPublication? {
    if (version.toString().contains("SNAPSHOT")) return null
    val enabled = providers.gradleProperty("plannedPublication").orNull ?: return null
    if (!enabled.toBooleanStrict()) return null
    val top = gradle.parent ?: gradle
    require(top.rootProject.rootDir == root) { "Use plannedPublication from the repository root" }
    val requested = top.startParameter.taskNames
    require(requested.singleOrNull()?.removePrefix(":") in setOf("release", "generatePublicationVersions")) {
        "Use plannedPublication only with root generatePublicationVersions or release"
    }
    val inputs = root.resolve("build/planned")
    val plan = root.resolve("build/$PLAN")
    val manifest = inputs.resolve(MANIFEST)
    require(plan.isFile && manifest.isFile) { "Missing publication preview" }
    val candidate = version.toString()
    val assignment = publicationAssignment(plan, manifest, candidate)
    return PlannedPublication(assignment, candidate)
}

fun publicationReceipt(root: File, previous: File?, comparison: String, absence: String?, sources: Set<File>): String {
    val build = root.resolve("build")
    val plan = build.resolve(PLAN)
    val header = plan.useLines { it.first().split('\t') }
    require(header[2] == comparison) { "Preview comparison version changed" }
    require(absence == null || (absence == "first-release" && comparison == "0.0.0" && previous == null))
    val evidence = releaseEvidence(comparison, previous, absence, true)
    val candidate = build.resolve("candidate")
    publicationFiles(candidate.resolve(MANIFEST), header[1])
    val files = listOf(plan, build.resolve("planned/$MANIFEST"))
    val saved = candidateReceipt(root, sources)
    require(saved == build.resolve("candidate.sha256").readText()) { "Stale candidate fingerprints" }
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(evidence.identity.toByteArray())
    if (evidence.absence == null) {
        for (name in listOf(MANIFEST, "publication-versions.tsv")) digest.update(requireNotNull(previous).resolve(name).digest().toByteArray())
    }
    digest.update(saved.toByteArray())
    files.forEach { digest.update(it.digest().toByteArray()) }
    return digest.digest().toHexString()
}

fun candidateReceipt(root: File, sources: Set<File>): String {
    val candidate = root.resolve("build/candidate")
    val names = setOf(MANIFEST, "aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log", "project-fingerprints.tsv")
    require(candidate.list().orEmpty().toSet() == names) { "Missing or unexpected candidate fingerprints" }
    val digest = MessageDigest.getInstance("SHA-256")
    (sources + names.map(candidate::resolve)).sortedBy { it.path }.forEach {
        digest.update(it.relativeTo(root).path.toByteArray())
        digest.update(it.digest().toByteArray())
    }
    return digest.digest().toHexString()
}
