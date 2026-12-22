package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.FingerprintExtension
import com.zegreatrob.tools.fingerprint.toHex
import org.gradle.api.Project
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.security.DigestOutputStream
import java.security.MessageDigest

private const val STAGE = "stageSelectivePublication"
private const val PLAN = "planSelectivePublication"

private fun List<String>.requests(name: String) = any { it == name || it == ":$name" }

fun Project.selectivePublication(previous: File, repository: File, uniformVersion: String? = null) {
    val builds = extensions.getByType(FingerprintExtension::class.java).includedBuilds.get()
    planSelectivePublication(builds.toList(), previous, repository, uniformVersion)
    tasks.register(STAGE) { task ->
        task.group = "publishing"
        task.description = "Stage the planned publications from the selected builds"
        builds.forEach { task.dependsOn(gradle.includedBuild(it).task(":$STAGE")) }
    }
    val requested = gradle.startParameter.taskNames
    if (!requested.requests(STAGE) && !requested.requests(PLAN)) return
    require(!(requested.requests(STAGE) && requested.requests(PLAN))) { "Run $PLAN and $STAGE separately" }
    val records = layout.buildDirectory.dir("selective").get().asFile
    val receipt = records.resolve("staging.txt")
    val roots = builds.sorted().associateWith { gradle.includedBuild(it).projectDir }
    val inputs = StagingInputs(rootDir, roots, previous, repository, uniformVersion, providers.gradleProperty("version").orNull)
    if (requested.requests(STAGE)) {
        require(receipt.isFile && records.resolve("plan.tsv").isFile) { "Missing selective publication plan. Run planSelectivePublication first." }
        require(receipt.readLines() == inputs.receipt(records)) { "Stale selective publication plan. Run planSelectivePublication again." }
    } else {
        // A failed prerequisite must not leave an earlier plan eligible for staging.
        Files.deleteIfExists(receipt.toPath())
        tasks.named(PLAN).configure { task ->
            task.doLast { receipt.writeText(inputs.receipt(records).joinToString("\n")) }
        }
    }
}

internal fun Project.participateInStaging(extension: FingerprintExtension) {
    val parent = gradle.parent ?: return
    if (!parent.startParameter.taskNames.requests(STAGE)) return
    val records = parent.startParameter.currentDir.resolve("build/selective")
    val location = records.resolve("staging.txt")
    if (!location.isFile || !records.resolve("plan.tsv").isFile) return
    val receipt = location.readLines()
    if (buildTreePath.removePrefix(":") !in receipt.drop(2)) return
    val repository = File(receipt.first())
    // Included roots can run before the composite script. Apply after their defaults, before children.
    afterEvaluate {
        val staging = StagingPlan(records)
        extension.assignedVersions.set(stagePublications(staging, repository))
        staging.upstreamBuilds(this).forEach { (producer, builds) ->
            val prerequisites = builds.map { parent.includedBuild(it.removePrefix(":")).task(":$STAGE") }
            producer.tasks.configureEach { it.dependsOn(prerequisites) }
        }
    }
}

private fun StagingPlan.upstreamBuilds(root: Project): Map<Project, Set<String>> {
    val versions = inventory.mapValues { it.value.version }
    val upstream = mutableMapOf<Project, MutableSet<String>>()
    for ((id, assignment) in plan) {
        val owner = assignment.owner
        if (owner.build != root.buildTreePath || assignment.action != PublicationAction.ADVANCE) continue
        val producer = root.project(owner.project)
        val directory = producer.file("build/publications/${owner.publication}")
        for (reference in inventory.getValue(id).references(id, directory, versions)) {
            val dependency = plan.getValue(reference)
            if (dependency.owner.build != owner.build && dependency.action == PublicationAction.ADVANCE) {
                upstream.getOrPut(producer) { mutableSetOf() }.add(dependency.owner.build)
            }
        }
    }
    return upstream
}

private class StagingInputs(
    val root: File,
    val builds: Map<String, File>,
    val previous: File,
    val repository: File,
    val uniform: String?,
    val version: String?,
) {
    fun receipt(records: File): List<String> {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(listOf(builds, previous, repository, uniform, version).toString().toByteArray())
        val inputs = (builds.values + root).distinct().flatMap { it.productionFiles() }
        val recordFiles = (builds.keys + "plan").flatMap { listOf(records.resolve("$it.tsv"), previous.resolve("$it.tsv")) }
        (inputs + recordFiles).distinct().sorted().forEach { file ->
            digest.update(file.absolutePath.toByteArray())
            digest.update(0)
            if (file.isFile) {
                val content = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { it.copyTo(DigestOutputStream(OutputStream.nullOutputStream(), content)) }
                digest.update(content.digest())
            }
        }
        return listOf(repository.absolutePath, digest.digest().toHex()) + builds.keys
    }

    private val ignored = setOf("build", ".gradle", ".git", ".kotlin", "node_modules")

    private val configuration = setOf("gradle", "kts", "properties", "toml", "lockfile")

    private fun File.productionFiles(): List<File> {
        fun File.inSources() = relativeTo(this@productionFiles).invariantSeparatorsPath.let { "/src/" in "/$it/" }
        return walkTopDown()
            .onEnter { directory ->
                directory == this || (
                    directory != repository && directory != previous && directory !in builds.values &&
                        !Files.isSymbolicLink(directory.toPath()) && (directory.name !in ignored || directory.inSources())
                    )
            }
            .filter { it.isFile && (it.extension in configuration || it.inSources()) }
            .toList()
    }
}
