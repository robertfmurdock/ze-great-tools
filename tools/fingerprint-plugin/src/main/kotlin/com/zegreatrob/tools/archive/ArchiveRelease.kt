package com.zegreatrob.tools.archive

import com.zegreatrob.tools.archive.internal.assign
import com.zegreatrob.tools.archive.internal.assignment
import com.zegreatrob.tools.archive.internal.publicationFiles
import com.zegreatrob.tools.archive.internal.releaseVersions
import com.zegreatrob.tools.includedPublicationManifest
import org.gradle.api.DefaultTask
import org.gradle.api.Incubating
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskProvider
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.security.MessageDigest

private const val INVENTORY = "publication-fingerprints.tsv"
private const val PLAN = "publication-plan.tsv"
private const val RECEIPT = "planned/preview.sha256"
private const val RECORD = "publication-versions.tsv"

fun Project.archivePublication(
    policy: ArchivePublication,
    sources: FileCollection,
    evidence: () -> ArchiveEvidence,
    accompanyingFiles: FileCollection = files(),
    independentVersion: ((String, String?, File) -> String)? = null,
): TaskProvider<Task> {
    require((policy.independentPlugin == null) == (independentVersion == null)) { "Supply one version choice for the independent plugin" }
    val root = rootDir
    val producer = gradle.includedBuild(policy.build).projectDir
    val manifest = includedPublicationManifest(policy.build)
    val candidate = version.toString()
    val output = layout.buildDirectory
    val snapshot = output.dir("archive-comparison")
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
    val receipt = output.file(RECEIPT)
    val approval = files(sources, accompanyingFiles, output.file(PLAN), output.file(RECORD), output.file("planned/$INVENTORY"))
    val verify = tasks.register("verifyPublicationPreview") { task ->
        task.group = "verification"
        task.description = "Reject stale publication evidence before consuming the plan"
        task.inputs.files(approval, receipt).withPathSensitivity(PathSensitivity.RELATIVE)
        task.doLast {
            policy.assignment(root, candidate).verifyRecord(root, candidate, evidence())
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
        task.inputs.files(manifest, sources).withPathSensitivity(PathSensitivity.RELATIVE)
        task.outputs.files(receipt, output.file(PLAN), output.file("planned/$INVENTORY"), output.file(RECORD))
        task.outputs.upToDateWhen { false }
        task.doLast {
            val target = output.get().asFile
            val plan = target.resolve(PLAN)
            java.nio.file.Files.deleteIfExists(receipt.get().asFile.toPath())
            java.nio.file.Files.deleteIfExists(plan.toPath())
            val release = evidence()
            val saved = snapshot.get().asFile.takeUnless { release.absence == "first-release" }
            val inventory = saved?.resolve(INVENTORY) ?: manifest.singleFile
            if (saved != null) {
                require(saved.resolve("checkout.sha256").readText() == checkoutDigest(root, sources, inventory)) { "Stale release comparison" }
            }
            val chosen = independentVersion?.invoke(candidate, policy.independentPlugin?.let(release::pluginOrigin), task.temporaryDir)
            val result = policy.plan(candidate, inventory, saved ?: producer, release, chosen)
            val preview = inventory.copyTo(target.resolve("planned/$INVENTORY"), overwrite = true)
            plan.writeText(result.record())
            val assignment = policy.assignment(plan, preview, candidate)
            require(policy.publicationFiles(manifest.singleFile, candidate).map { it.role } == assignment.files.map { it.role }) {
                "Candidate publications changed since comparison"
            }
            target.resolve(RECORD).writeText(assignment.releaseVersions(candidate).record())
            assignment.verifyRecord(root, candidate, evidence())
            receipt.get().asFile.writeText(policy.receipt(root, approval))
            task.logger.quiet(result.preview())
        }
    }
}

private fun ArchivePublication.policyRecord() = listOf(build, group, independentPlugin, allowDeferred).joinToString("\t")

private fun ArchivePublication.receipt(root: File, files: FileCollection) = policyRecord() + "\t" + checkoutDigest(root, files)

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
    val receipt = root.resolve("build/$RECEIPT")
    require(receipt.isFile) { "Missing publication preview" }
    require(receipt.readText().substringBeforeLast('\t') == policy.policyRecord()) { "Archive policy changed since planning" }
    return policy.assignment(root, version.toString())
}

internal fun ArchivePublication.assignment(root: File, candidate: String): PublicationAssignment {
    val output = root.resolve("build")
    val plan = output.resolve(PLAN)
    val manifest = output.resolve("planned/$INVENTORY")
    require(plan.isFile && manifest.isFile) { "Missing publication preview" }
    return assignment(plan, manifest, candidate)
}

internal fun PublicationAssignment.verifyRecord(root: File, candidate: String, release: ArchiveEvidence) {
    val header = root.resolve("build/$PLAN").useLines { it.first().split('\t') }
    require(header[2] == release.version) { "Preview comparison version changed" }
    require(header[4] == release.identity) { "Release evidence changed since planning" }
    require(root.resolve("build/$RECORD").readText() == releaseVersions(candidate).record()) {
        "Publication record differs from plan"
    }
}

fun Project.applyArchivePublication(assignment: PublicationAssignment): TaskProvider<Task> = tasks.named(applyVerifiedArchivePublication(assignment).name)

@Incubating
@DisableCachingByDefault(because = "Verifies this invocation's generated publication files")
abstract class VerifyPlannedPublication : DefaultTask() {
    @get:Internal
    lateinit var generation: VerifiedMavenGeneration
        internal set
}

@Incubating
fun Project.applyVerifiedArchivePublication(assignment: PublicationAssignment): TaskProvider<VerifyPlannedPublication> {
    assignment.assign(this)
    val producer = rootDir
    val candidate = version.toString()
    return tasks.register("verifyPlannedPublication", VerifyPlannedPublication::class.java) { task ->
        task.group = "verification"
        task.description = "Check generated Maven metadata against the planned assignments"
        val inventory = tasks.named("generatePublicationFingerprints", com.zegreatrob.tools.PublicationFingerprintsTask::class.java).flatMap { it.manifest }
        task.inputs.file(inventory).withPathSensitivity(PathSensitivity.NONE)
        task.doLast {
            require(assignment.candidate == candidate)
            task.generation = assignment.verifyMavenGeneration(inventory.get().asFile, producer)
        }
    }
}
