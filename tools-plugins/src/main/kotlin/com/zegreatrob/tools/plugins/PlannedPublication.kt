package com.zegreatrob.tools.plugins

import org.gradle.api.Project
import java.io.File
import java.security.MessageDigest

private const val PLAN = "publication-plan.tsv"
private const val MANIFEST = "publication-fingerprints.tsv"

class PlannedPublication internal constructor(
    private val assignment: PublicationAssignment,
    private val candidate: String,
    val checking: Boolean,
) {
    private val versions = assignment.releaseVersions(candidate)
    internal val plugins = versions.selectedPlugins()
    val selectsDashboard = versions.dashboardVersion() == candidate
    val hasAdditions = candidate in assignment.versions.values

    fun assign(tools: Project) {
        assignment.assign(tools)
    }

    fun verifyPreflight(root: File) {
        val tools = root.resolve("tools")
        assignment.validateMetadata(tools.resolve("build/$MANIFEST"), candidate, tools)
        require(root.resolve("build/publication-versions.tsv").readText() == versions.record()) {
            "Publication record differs from plan"
        }
    }
}

fun Project.plannedPublication(root: File): PlannedPublication? {
    if (version.toString().contains("SNAPSHOT")) return null
    val top = gradle.parent ?: gradle
    val requested = top.startParameter.taskNames.map { it.removePrefix(":") }
    val plannedTasks = setOf("checkRelease", "release", "releaseAndDistribute", "generatePublicationVersions")
    if (requested.none { it in plannedTasks }) return null
    require(top.rootProject.rootDir == root && requested.size == 1) { "Run one stable release task from the repository root" }
    require(top.startParameter.excludedTaskNames.isEmpty()) { "Cannot exclude stable release tasks" }
    val inputs = root.resolve("build/planned")
    val plan = root.resolve("build/$PLAN")
    val manifest = inputs.resolve(MANIFEST)
    require(plan.isFile && manifest.isFile) { "Missing publication preview" }
    val candidate = version.toString()
    val assignment = publicationAssignment(plan, manifest, candidate)
    return PlannedPublication(assignment, candidate, checking = requested.single() == "checkRelease")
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
    val files = listOf(plan, build.resolve("planned/$MANIFEST"), build.resolve("planned/$CLI_RECORD"), build.resolve("planned/cli-downloads.md"), root.resolve("command-line-tools/build/cli-inputs.tsv"))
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
    (sources + names.map(candidate::resolve) + root.resolve("build/$DASHBOARD_RECORD")).sortedBy { it.path }.forEach {
        digest.update(it.relativeTo(root).path.toByteArray())
        digest.update(it.digest().toByteArray())
    }
    return digest.digest().toHexString()
}
