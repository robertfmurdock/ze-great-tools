package com.zegreatrob.tools.plugins

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File

fun Project.assignPublicationVersions(inputs: File) {
    val assignment = publicationAssignment(inputs.resolve("publication-plan.tsv"), inputs.resolve("publication-fingerprints.tsv"), version.toString())
    assignment.assign(this)
}

internal fun PublicationAssignment.assign(tools: Project) {
    projects.forEach { (path, assigned) -> tools.project(path).version = assigned }
}

fun Project.publicationArtifacts() = subprojects.flatMap { child ->
    val publishing = child.extensions.findByType(PublishingExtension::class.java)
    publishing?.publications?.withType(MavenPublication::class.java)?.flatMap { it.artifacts.map { artifact -> artifact.file } } ?: emptyList()
}

@DisableCachingByDefault(because = "Verifies generated descriptors before publication")
abstract class VerifyPublication : DefaultTask() {
    @get:Input
    abstract val candidate: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val plan: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val preview: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val generated: RegularFileProperty

    @get:Internal
    abstract val toolsDirectory: DirectoryProperty

    @TaskAction
    open fun verify() {
        validatedFiles()
    }

    internal fun validatedFiles(): Pair<PublicationAssignment, List<PublicationFile>> {
        val version = candidate.get()
        val assignment = publicationAssignment(plan.get().asFile, preview.get().asFile, version)
        val manifest = generated.get().asFile
        val tools = toolsDirectory.get().asFile
        return assignment to assignment.validateMetadata(manifest, version, tools)
    }
}

internal fun PublicationAssignment.validateMetadata(manifest: File, version: String, tools: File): List<PublicationFile> {
    val rows = publicationFiles(manifest, version, versions::get)
    val graph = inventory(rows, tools, versions::get)
    require(graph.keys == versions.keys)
    require(rows.map { it.role } == files.map { it.role }) { "Publication files changed since preview" }
    return rows
}

@DisableCachingByDefault(because = "Adds files to an existing isolated Maven repository")
abstract class RehearsePublication : VerifyPublication() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val artifacts: ConfigurableFileCollection

    @get:Internal
    @get:Option(option = "repository", description = "Absolute path to an isolated file repository containing the retained release")
    abstract val repository: Property<String>

    override fun verify() {
        val (assignment, rows) = validatedFiles()
        val version = candidate.get()
        val tools = toolsDirectory.get().asFile
        val repository = File(repository.get())
        require(repository.isAbsolute && repository.isDirectory)
        val sources = artifacts.files.associateBy { it.digest() }
        val additions = rows.mapNotNull { row ->
            val target = repository.resolve(row.mavenPath())
            val candidateDirectory = target.parentFile.resolveSibling(version)
            require(!candidateDirectory.exists()) { "Candidate already staged at $candidateDirectory" }
            if (row.version != version) {
                require(target.isFile && target.digest() == row.digest) { "Missing or changed retained file $target" }
                return@mapNotNull null
            }
            val directory = row.directory(tools)
            val source = when (row.extension) {
                "pom" -> directory.resolve("pom-default.xml")
                "module" -> directory.resolve("module.json")
                else -> sources.getValue(row.digest)
            }
            require(source.digest() == row.digest && source.length() == row.bytes)
            Triple(source, target, row.digest)
        }
        additions.forEach { (source, target, digest) ->
            source.copyTo(target)
            check(target.digest() == digest)
        }
        val bytes = additions.sumOf { it.second.length() }
        logger.quiet("Staged ${additions.size} files, $bytes bytes (preview estimate ${assignment.selectedBytes})")
    }
}
