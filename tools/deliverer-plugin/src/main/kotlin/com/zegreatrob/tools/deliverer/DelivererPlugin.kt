package com.zegreatrob.tools.deliverer

import com.zegreatrob.tools.archive.ArchiveEvidence
import com.zegreatrob.tools.archive.ArchivePublication
import com.zegreatrob.tools.archive.GitHubComparison
import com.zegreatrob.tools.archive.archivePublication
import com.zegreatrob.tools.compareManifests
import com.zegreatrob.tools.parseManifest
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
import java.io.File

abstract class DelivererExtension @javax.inject.Inject constructor(private val project: Project) {
    abstract val candidateVersion: Property<String>
    abstract val repository: DirectoryProperty
    abstract val warningsAsErrors: Property<Boolean>
    internal var assignments = emptyMap<String, String>()
    internal val references = linkedMapOf<String, Set<String>>()
    internal var identity = emptyList<String>()
    internal abstract val before: RegularFileProperty
    internal abstract val previous: RegularFileProperty
    internal abstract val comparison: RegularFileProperty

    fun publication(id: String, vararg managed: String) {
        require(assignments.isEmpty()) { "Declare publications before mavenPublications()" }
        require(references.put(id, managed.toSet()) == null) { "Duplicate publication $id" }
    }

    fun mavenPublications(vararg producers: Project) {
        val sources = producers.toList().ifEmpty { listOf(project) }
        project.stageMaven(this, sources)
    }

    fun githubArchive(
        archive: ArchivePublication,
        repositoryName: String,
        sources: FileCollection,
        accompanyingFiles: FileCollection,
        independentVersion: ((String, String?, File) -> String)? = null,
    ): TaskProvider<Task> = with(project) {
        val version = providers.environmentVariable("PREVIOUS_VERSION").orNull
        val commit = providers.environmentVariable("PREVIOUS_COMMIT").orNull
        val directory = providers.environmentVariable("PREVIOUS_ASSETS").orNull
        val absence = providers.environmentVariable("PUBLICATION_ABSENCE").orNull
        if (version != null && commit != null && directory != null && absence == null) {
            return@with archivePublication(archive, sources, GitHubComparison(repositoryName, version, commit, file(directory)), accompanyingFiles, independentVersion)
        }
        // Ordinary checks configure the same tasks without any release environment.
        return@with archivePublication(archive, sources, evidence = {
            require(absence == "first-release" && version == null && commit == null && directory == null) {
                "Repeat comparison with PREVIOUS_VERSION, PREVIOUS_COMMIT and PREVIOUS_ASSETS or confirm a first release"
            }
            ArchiveEvidence.firstRelease()
        }, accompanyingFiles, independentVersion)
    }

    fun fromTagger() = project.providers.environmentVariable("TAGGER_VERSION")

    class Fingerprints internal constructor(internal val baseline: File, internal val current: File)

    fun fromFingerprint(baseline: File, current: File) = Fingerprints(baseline, current)

    fun selective(baseline: String, revision: String, scope: String, release: File, report: Fingerprints) {
        selective(baseline, revision, scope, release, report.current)
        before.set(report.baseline)
    }

    fun selective(baseline: String, revision: String, scope: String, release: File, report: File) {
        require(assignments.isEmpty()) { "Choose evidence before mavenPublications()" }
        require(identity.isEmpty()) { "Choose one comparison" }
        identity = listOf(baseline, revision, scope)
        previous.set(release)
        comparison.set(report)
    }
}

class DelivererPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create("deliverer", DelivererExtension::class.java, project)
        extension.warningsAsErrors.convention(false)
        project.tasks.register("previewDelivery", PreviewDelivery::class.java) { task ->
            task.group = "publishing"
            task.description = "Preview publication versions and reasons without uploading"
            task.candidate.set(extension.candidateVersion)
            task.references.set(project.provider { extension.references })
            task.identity.set(project.provider { extension.identity })
            task.before.set(extension.before)
            task.previous.set(extension.previous)
            task.comparison.set(extension.comparison)
            task.output.set(project.layout.buildDirectory.file("deliverer/plan.tsv"))
        }
    }
}

@CacheableTask
abstract class PreviewDelivery : DefaultTask() {
    @get:Input abstract val candidate: Property<String>

    @get:Input abstract val references: MapProperty<String, Set<String>>

    @get:Input abstract val identity: ListProperty<String>

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val before: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val previous: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val comparison: RegularFileProperty

    @get:OutputFile abstract val output: RegularFileProperty

    @TaskAction
    fun preview() {
        val selections = plan(
            references.get().toSortedMap(),
            candidate.get(),
            identity.get(),
            previous.orNull?.asFile?.readLines().orEmpty(),
            comparisonRows(identity.get(), before.orNull?.asFile, comparison.orNull?.asFile),
        )
        val text = selections.renderPlan()
        output.get().asFile.writeText(text)
        logger.quiet(text.trimEnd())
    }
}

internal fun comparisonRows(identity: List<String>, before: File?, current: File?): List<String> {
    if (before == null) return current?.readLines().orEmpty()
    val baseline = parseManifest(before.readLines(), "baseline")
    val candidate = parseManifest(requireNotNull(current).readLines(), "candidate")
    require(baseline.target == identity.last()) { "Fingerprint scope mismatch" }
    return listOf((listOf("comparison-v1") + identity).joinToString("\t")) + compareManifests(baseline, candidate).map { finding ->
        val reason = if (finding.status == "changed") finding.differences.keys.joinToString(prefix = "\tfiles ") else ""
        "${finding.key}\t${finding.status}$reason"
    }
}

internal fun Map<String, Selection>.renderPlan() = entries.joinToString("\n", postfix = "\n") { (id, choice) ->
    val action = if (choice.advance) "ADVANCE" else "RETAIN"
    "$id\t${choice.version}\t$action\t${choice.reason}"
}
