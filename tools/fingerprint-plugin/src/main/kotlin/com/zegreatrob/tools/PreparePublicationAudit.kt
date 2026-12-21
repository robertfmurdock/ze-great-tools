package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.row
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.configuration.BuildFeatures
import org.gradle.api.execution.TaskExecutionGraph
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.invocation.Gradle
import org.gradle.api.publish.maven.tasks.GenerateMavenPom
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.api.publish.tasks.GenerateModuleMetadata
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

@DisableCachingByDefault(because = "Copies a bundled init script")
internal abstract class PreparePublicationAudit @Inject constructor(private val features: BuildFeatures) : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val inventory: RegularFileProperty

    @get:OutputFile
    abstract val script: RegularFileProperty

    @TaskAction
    fun prepare() {
        script.get().asFile.writeBytes(requireNotNull(javaClass.getResource("/publication-audit.gradle")).readBytes())
    }

    // Called during graph configuration by the init script, never as a task action.
    fun observeCoverage(builds: List<Gradle>, repository: String) {
        require(!features.configurationCache.active.get()) { "Publication audit requires --no-configuration-cache" }
        project.gradle.taskGraph.whenReady { verifyCoverage(builds, repository) }
    }

    private fun verifyCoverage(builds: List<Gradle>, repository: String) {
        val expected = builds.flatMap { it.taskGraph.expectedFiles(repository) }
        if (expected.isEmpty()) throw GradleException("Coverage unavailable: no enabled Maven publications for $repository")
        val generator = project.tasks.named("generatePublicationFingerprints", PublicationFingerprintsTask::class.java).get()
        val lines = generator.manifest.get().asFile.readLines()
        val header = row("publication-fingerprints-v1", generator.buildVersion.get(), generator.targetSelection.get(), "complete")
        require(lines.firstOrNull() == header) { "Coverage unavailable: expected $header" }
        val selected = lines.drop(1).mapIndexed { index, line ->
            val entry = parseEntry(line, "inventory", index + 2)
            PublicationFile(entry.owner, entry.coordinate, entry.version, entry.role)
        }
        val findings = coverageFindings(expected, selected)
        if (findings.isNotEmpty()) {
            findings.forEach { logger.quiet(it) }
            throw GradleException("Publication coverage mismatch")
        }
        logger.quiet("Verified $repository coverage: ${expected.distinctBy { it.owner }.size} publications, ${expected.size} files")
    }
}

private data class PublicationFile(val owner: List<String>, val coordinate: Coordinate, val version: String, val role: Role) {
    override fun toString() = "${owner.joinToString(" ")} $coordinate:$version $role"
}

private fun coverageFindings(expected: List<PublicationFile>, selected: List<PublicationFile>): List<String> {
    val release = expected.toSet()
    val inventory = selected.toSet()
    return buildList {
        addAll((release - inventory).map { "Missing $it" }.sorted())
        addAll((inventory - release).map { "Extra $it" }.sorted())
        if (expected.size != release.size) add("Duplicate release file")
        if (selected.size != inventory.size) add("Duplicate inventory file")
        (release + inventory).groupBy { it.coordinate to it.version }.forEach { (key, files) ->
            val owners = files.map { it.owner }.distinct().map { it.joinToString(" ") }.sorted()
            if (owners.size > 1) add("Ambiguous ${key.first}:${key.second} owners: ${owners.joinToString()}")
        }
    }
}

private fun TaskExecutionGraph.expectedFiles(repository: String) = allTasks.filterIsInstance<PublishToMavenRepository>()
    .filter { it.enabled && it.repository.name == repository }
    .flatMap { task ->
        val build = task.project.rootProject.let { it.buildTreePath.takeUnless { path -> path == ":" } ?: it.name }
        val publication = task.publication
        val owner = listOf(build, task.project.path, publication.name).map { row(it) }
        val coordinate = Coordinate(row(publication.groupId), row(publication.artifactId))
        roles(task).map { PublicationFile(owner, coordinate, row(publication.version), it) }
    }

private fun TaskExecutionGraph.roles(task: PublishToMavenRepository): List<Role> {
    val dependencies = getDependencies(task).filter { it.project == task.project }
    val suffix = task.publication.name.replaceFirstChar { it.uppercaseChar() } + "Publication"
    require(dependencies.any { it is GenerateMavenPom && it.name == "generatePomFileFor$suffix" && it.enabled }) {
        "Coverage unavailable: no enabled POM for ${task.project.buildTreePath} ${task.publication.name}"
    }
    return buildList {
        add(Role("pom", ""))
        if (dependencies.any { it is GenerateModuleMetadata && it.name == "generateMetadataFileFor$suffix" && it.enabled }) {
            add(Role("module", ""))
        }
        task.publication.artifacts.forEach { add(Role(row(it.extension), row(it.classifier.orEmpty()))) }
    }
}
