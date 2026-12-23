package com.zegreatrob.tools.archive

import com.zegreatrob.tools.includedPublicationManifest
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.Directory
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskProvider
import java.io.File
import java.security.MessageDigest

private const val INVENTORY = "publication-fingerprints.tsv"
private const val PLAN = "publication-plan.tsv"
private const val RECORD = "publication-versions.tsv"

fun Project.archivePublication(
    policy: ArchivePublication,
    sources: FileCollection,
    previous: Provider<String>,
    assets: Provider<Directory>,
    absence: Provider<String>,
    accompanyingFiles: FileCollection = files(),
    independentVersion: ((String, PublicationVersions?, File) -> String)? = null,
): TaskProvider<Task> {
    val root = rootDir
    val producer = gradle.includedBuild(policy.build).projectDir
    val manifest = includedPublicationManifest(policy.build)
    val candidate = version.toString()
    val output = layout.buildDirectory
    val snapshot = assets.map { it.dir("comparison") }
    if (assets.isPresent) {
        tasks.named("prepareReleaseComparison").configure { comparison ->
            comparison.inputs.files(manifest, sources).withPathSensitivity(PathSensitivity.RELATIVE)
            comparison.doLast {
                val saved = snapshot.get().asFile
                val inventory = manifest.singleFile
                policy.publicationFiles(inventory, candidate).forEach { row ->
                    val descriptor = when (row.extension) {
                        "pom" -> "pom-default.xml"
                        "module" -> "module.json"
                        else -> return@forEach
                    }
                    row.directory(producer).resolve(descriptor).copyTo(row.directory(saved).resolve(descriptor), overwrite = true)
                }
                inventory.copyTo(saved.resolve(INVENTORY), overwrite = true)
                saved.resolve("checkout.sha256").writeText(checkoutDigest(root, sources, inventory))
            }
        }
    }
    val receipt = output.file("planned/preview.sha256")
    val approval = files(sources, accompanyingFiles, output.file(PLAN), output.file(RECORD), output.file("planned/$INVENTORY"))
    val verify = tasks.register("verifyPublicationPreview") { task ->
        task.group = "verification"
        task.description = "Reject stale publication evidence before consuming the plan"
        task.inputs.files(approval, receipt, assets.map { listOf(it) }.orElse(emptyList())).withPathSensitivity(PathSensitivity.RELATIVE)
        task.doLast {
            policy.assignment(root, candidate).verifyRecord(root, candidate, previous.orNull, assets.orNull?.asFile, absence.orNull)
            require(receipt.get().asFile.readText() == policy.receipt(root, approval)) { "Stale publication preview" }
        }
    }
    val metadata = gradle.includedBuild(policy.build).task(":verifyPlannedPublication")
    tasks.register("verifyArchivePublication") { task ->
        task.group = "verification"
        task.description = "Verify the approved plan and generated publication metadata"
        task.dependsOn(verify, metadata)
    }
    return tasks.register("planPublication") { task ->
        task.group = "publishing"
        task.description = "Plan Maven and Portal versions from the verified release comparison"
        task.inputs.files(manifest, sources, assets.map { listOf(it) }.orElse(emptyList())).withPathSensitivity(PathSensitivity.RELATIVE)
        task.outputs.files(receipt, output.file(PLAN), output.file("planned/$INVENTORY"), output.file(RECORD))
        task.outputs.upToDateWhen { false }
        task.doLast {
            val target = output.get().asFile
            val plan = target.resolve(PLAN)
            java.nio.file.Files.deleteIfExists(receipt.get().asFile.toPath())
            java.nio.file.Files.deleteIfExists(plan.toPath())
            val prior = previous.orNull
            val directory = assets.orNull?.asFile
            val first = absence.orNull == "first-release"
            require(if (first) prior == null && directory == null else prior != null && directory != null && !absence.isPresent) {
                "Expected a staged previous release or a confirmed first release"
            }
            val version = prior ?: "0.0.0"
            val saved = snapshot.orNull?.asFile
            val inventory = saved?.resolve(INVENTORY) ?: manifest.singleFile
            if (saved != null) {
                require(saved.resolve("checkout.sha256").readText() == checkoutDigest(root, sources, inventory)) { "Stale release comparison" }
            }
            val evidence = releaseEvidence(version, directory, absence.orNull, true)
            val versions = if (evidence.absence == null) {
                requireNotNull(readVersions(version, requireNotNull(directory).resolve(RECORD).readText()))
            } else {
                null
            }
            val chosen = independentVersion?.invoke(candidate, versions, task.temporaryDir)
            val result = policy.plan(candidate, version, inventory, saved ?: producer, directory, absence.orNull, independentVersion = chosen)
            require(result.evidence == evidence.identity) { "Release evidence changed during planning" }
            val preview = inventory.copyTo(target.resolve("planned/$INVENTORY"), overwrite = true)
            plan.writeText(result.record())
            val assignment = policy.assignment(plan, preview, candidate)
            require(policy.publicationFiles(manifest.singleFile, candidate).map { it.role } == assignment.files.map { it.role }) {
                "Candidate publications changed since comparison"
            }
            target.resolve(RECORD).writeText(assignment.releaseVersions(candidate).record())
            assignment.verifyRecord(root, candidate, prior, directory, absence.orNull)
            receipt.get().asFile.writeText(policy.receipt(root, approval))
            task.logger.quiet(result.preview())
        }
    }
}

private fun ArchivePublication.receipt(root: File, files: FileCollection) = listOf(build, group, independentPlugin, allowDeferred, checkoutDigest(root, files)).joinToString("\t")

private fun checkoutDigest(root: File, sources: FileCollection, inventory: File? = null): String {
    val digest = MessageDigest.getInstance("SHA-256")
    sources.files.sortedBy { it.path }.forEach {
        digest.update(it.relativeTo(root).path.toByteArray())
        digest.update(it.digest().toByteArray())
    }
    if (inventory != null) digest.update(inventory.digest().toByteArray())
    return digest.digest().toHexString()
}

fun Project.archiveAssignment(policy: ArchivePublication, root: File, plannedTasks: Set<String>): PublicationAssignment? {
    if (version.toString().contains("SNAPSHOT")) return null
    val top = gradle.parent ?: gradle
    val requested = top.startParameter.taskNames.map { it.removePrefix(":") }
    if (requested.none { it in plannedTasks }) return null
    require(top.rootProject.rootDir == root && requested.size == 1) { "Run one stable release task from the repository root" }
    require(top.startParameter.excludedTaskNames.isEmpty()) { "Cannot exclude stable release tasks" }
    return policy.assignment(root, version.toString())
}

internal fun ArchivePublication.assignment(root: File, candidate: String): PublicationAssignment {
    val output = root.resolve("build")
    val plan = output.resolve(PLAN)
    val manifest = output.resolve("planned/$INVENTORY")
    require(plan.isFile && manifest.isFile) { "Missing publication preview" }
    return assignment(plan, manifest, candidate)
}

internal fun PublicationAssignment.verifyRecord(root: File, candidate: String, previous: String?, assets: File?, absence: String?) {
    val header = root.resolve("build/$PLAN").useLines { it.first().split('\t') }
    require(header[2] == (previous ?: "0.0.0")) { "Preview comparison version changed" }
    require(if (previous == null) absence == "first-release" && assets == null else absence == null && assets != null)
    val release = releaseEvidence(header[2], assets, absence, true)
    require(header[4] == release.identity) { "Release evidence changed since planning" }
    require(root.resolve("build/$RECORD").readText() == releaseVersions(candidate).record()) {
        "Publication record differs from plan"
    }
}

fun Project.applyArchivePublication(assignment: PublicationAssignment): TaskProvider<Task> {
    assignment.assign(this)
    val producer = rootDir
    val candidate = version.toString()
    return tasks.register("verifyPlannedPublication") { task ->
        task.group = "verification"
        task.description = "Check generated Maven metadata against the planned assignments"
        val inventory = tasks.named("generatePublicationFingerprints", com.zegreatrob.tools.PublicationFingerprintsTask::class.java).flatMap { it.manifest }
        task.inputs.file(inventory).withPathSensitivity(PathSensitivity.NONE)
        task.doLast {
            assignment.validateMetadata(inventory.get().asFile, candidate, producer)
        }
    }
}
