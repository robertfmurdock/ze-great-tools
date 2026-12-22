package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.toHex
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.security.MessageDigest

fun Project.planSelectivePublication(builds: List<String>, previous: File, repository: File, uniformVersion: String? = null) {
    require(builds.isNotEmpty() && "plan" !in builds) { "Select included builds with names distinct from plan.tsv" }
    tasks.register("planSelectivePublication", PlanSelectivePublication::class.java) { task ->
        task.group = "publishing"
        task.description = "Plan local Maven additions from included build inventories"
        task.previous.set(previous)
        task.repository.set(repository)
        task.uniformVersion.set(uniformVersion)
        task.output.set(layout.buildDirectory.dir("selective"))
        builds.forEach {
            task.roots.put(it, gradle.includedBuild(it).projectDir.absolutePath)
            task.inventories.from(includedPublicationManifest(it))
        }
        // Generated descriptors and repository availability must be checked even on replay.
        task.outputs.upToDateWhen { false }
    }
}

@DisableCachingByDefault(because = "Checks the live staging repository")
abstract class PlanSelectivePublication : DefaultTask() {
    @get:Input abstract val roots: MapProperty<String, String>

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val previous: DirectoryProperty

    @get:Internal abstract val repository: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inventories: ConfigurableFileCollection

    @get:OutputDirectory abstract val output: DirectoryProperty

    @get:Optional @get:Input
    abstract val uniformVersion: Property<String>

    @get:Input
    @get:Option(option = "candidate", description = "Fresh Maven version")
    abstract val candidate: Property<String>

    @TaskAction
    fun plan() {
        val destination = output.get().asFile
        val baseline = previous.get().asFile
        require(destination.canonicalFile != baseline.canonicalFile)
        val plan = destination.resolve("plan.tsv")
        plan.delete()
        val inputs = roots.get().mapValues { (_, path) -> inventories.files.single { it.parentFile.parentFile == File(path) } }
        val rows = planRows(inputs, roots.get(), baseline, uniformVersion.orNull, candidate.get(), repository.get().asFile)
        inputs.forEach { (name, file) -> file.copyTo(destination.resolve("$name.tsv"), overwrite = true) }
        plan.writeText(rows.sorted().joinToString("\n", prefix = "${PLAN_HEADER}\n", postfix = "\n"))
    }
}

private fun planRows(
    inputs: Map<String, File>,
    roots: Map<String, String>,
    baseline: File,
    uniformVersion: String?,
    next: String,
    repository: File,
): List<String> {
    val comparisons = inputs.map { (name, file) ->
        compareBuild(name, file, baseline.resolve("$name.tsv"))
    }
    val publications = comparisons.flatMap { it.publications.entries }.associate { it.toPair() }
    require(publications.isNotEmpty() && publications.size == comparisons.sumOf { it.publications.size }) { "Empty or overlapping inventories" }
    val versions = previousVersions(baseline, uniformVersion, publications)
    val comparisonVersions = publications.mapValues { it.value.version }
    val references = publications.mapValues { (id, publication) ->
        val (build, project, name) = publication.owner
        val projectDir = File(roots.getValue(build.removePrefix(":")), project.removePrefix(":").replace(':', '/'))
        val descriptors = projectDir.resolve("build/publications/$name")
        publication.references(id, descriptors, comparisonVersions)
    }
    val changes = comparisons.flatMap { it.changes.entries }.associate { it.toPair() }
    val reasons = advancing(references, changes)
    require(next.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]*")) && next !in versions.values) { "Expected a fresh candidate version" }
    return publications.map { (id, publication) ->
        val reason = reasons[id]
        val version = if (reason == null) versions.getValue(id.toString()) else next
        val directory = repository.mavenDirectory(id, version)
        if (reason == null) {
            publication.files.keys.forEach { directory.requireArtifact(id, version, it) }
        } else {
            require(!directory.exists()) { "Already staged $id:$version" }
        }
        val action = if (reason == null) "retain" else "advance"
        (listOf(id, version, action, reason ?: "unchanged") + publication.owner).joinToString("\t")
    }
}

private fun previousVersions(baseline: File, uniformVersion: String?, publications: Map<Coordinate, Publication>): Map<String, String> {
    val prior = baseline.resolve("plan.tsv")
    val versions = uniformVersion?.let { version ->
        require(!prior.exists() && publications.values.all { it.version == version }) { "Expected a uniform release at $version" }
        publications.keys.associate { it.toString() to version }
    } ?: prior.decisions().mapValues { it.value.version }
    require(versions.keys == publications.keys.map { it.toString() }.toSet()) { "Incomplete previous assignments" }
    return versions
}

private const val PLAN_HEADER = "coordinate\tversion\taction\treason\tbuild\tproject\tpublication"

internal data class Assignment(val version: String, val advance: Boolean, val owner: List<String>)

internal fun File.decisions(): Map<String, Assignment> {
    val lines = readLines()
    require(lines.first() == PLAN_HEADER)
    val rows = lines.drop(1).map { it.split('\t') }
    require(rows.all { it.size == 7 && it.none(String::isBlank) && it[2] in setOf("advance", "retain") })
    return rows.associate { it[0] to Assignment(it[1], it[2] == "advance", it.drop(4)) }.also { require(it.size == rows.size) }
}

private data class Comparison(val publications: Map<Coordinate, Publication>, val changes: Map<Coordinate, String>)

private fun compareBuild(name: String, file: File, previous: File): Comparison {
    val before = parseManifest(previous.readLines(), "previous $name")
    val after = parseManifest(file.readLines(), "candidate $name")
    require(after.publications.isNotEmpty() && before.publications.keys == after.publications.keys) { "Inventory changed in $name" }
    require(after.publications.values.all { it.owner.first() == ":$name" }) { "Unexpected build in $name" }
    val changes = compareManifests(before, after).filter { it.differences.isNotEmpty() }
    return Comparison(after.publications, changes.associate { it.key to it.differences.keys.joinToString(prefix = "files ") })
}

private fun advancing(graph: Map<Coordinate, Set<Coordinate>>, changes: Map<Coordinate, String>): Map<Coordinate, String> {
    val reasons = changes.toMutableMap()
    do {
        val before = reasons.size
        graph.forEach { (owner, dependencies) ->
            dependencies.firstOrNull { it in reasons }?.let { reasons.putIfAbsent(owner, "references $it") }
        }
    } while (before != reasons.size)
    return reasons
}

internal fun File.mavenDirectory(id: Coordinate, version: String) = resolve("${id.group.replace('.', '/')}/${id.artifact}/$version")

internal fun File.requireArtifact(id: Coordinate, version: String, role: Role): File {
    val suffix = role.classifier.takeIf { it.isNotEmpty() }?.let { "-$it" }.orEmpty()
    val artifact = resolve("${id.artifact}-$version$suffix.${role.extension}")
    require(artifact.isFile) { "Missing artifact $artifact" }
    return artifact
}

internal fun File.checkedDescriptor(evidence: Evidence): File {
    require(MessageDigest.getInstance("SHA-256").digest(readBytes()).toHex() == evidence.digest) { "Descriptor mismatch: $this" }
    return this
}
