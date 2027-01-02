package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.AggregateFingerprintsTask
import com.zegreatrob.tools.fingerprint.FingerprintExtension
import com.zegreatrob.tools.fingerprint.compareProjects
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.io.IOException
import java.nio.file.Files

internal fun Project.registerReleaseComparison(extension: FingerprintExtension) {
    val decide = releaseDecisionRequested()
    val replays = files()
    if (decide) {
        replays.from(layout.buildDirectory.file(REPLAY_FILE))
        replays.from(
            extension.includedBuilds.orElse(emptySet()).map { builds ->
                builds.map { gradle.includedBuild(it).projectDir.resolve("build/$REPLAY_FILE") }
            },
        )
    }
    val run = gradle.sharedServices.registerIfAbsent("fingerprintRelease", ReleaseRun::class.java) {}
    val aggregate = tasks.named("aggregateFingerprints", AggregateFingerprintsTask::class.java)
    // Only successful production publishes paths. The independent report still runs after a failed dependency.
    val ready = tasks.register("prepareReleaseComparison") { task ->
        val digest = aggregate.flatMap { it.outputFile }
        val log = aggregate.flatMap { it.outputManifestFile }
        val projects = aggregate.flatMap { it.projectManifest }
        val publications = aggregate.flatMap { it.publicationManifest }
        task.inputs.files(aggregate, replays)
        task.usesService(run)
        task.doLast {
            run.get().current = CurrentFiles(digest.get().asFile, log.get().asFile, projects.get().asFile, publications.orNull?.asFile, replays.files)
        }
    }
    val report = tasks.register("reportReleaseComparison") { task ->
        task.mustRunAfter(ready)
        task.usesService(run)
        task.doLast { run.get().compare() }
    }
    tasks.register("compareRelease", CompareReleaseTask::class.java) { task ->
        task.group = "verification"
        task.description = "Compare the checkout with a release fingerprint"
        task.tag.set(version.toString())
        task.decide.set(decide)
        task.checkout.set(layout.projectDirectory)
        task.run.set(run)
        task.usesService(run)
        task.finalizedBy(ready, report)
    }
}

@DisableCachingByDefault(because = "Requests a fresh release comparison")
abstract class CompareReleaseTask : DefaultTask() {
    @get:Internal
    @get:Option(option = "directory", description = "Saved release directory or empty GitHub staging directory")
    abstract val directory: DirectoryProperty

    @get:Internal
    @get:Option(option = "reports", description = "Request log or all reports on non-match")
    abstract val reports: Property<Reports>

    @get:Internal
    @get:Option(option = "github", description = "Download from the configured release tag using gh")
    abstract val github: Property<Boolean>

    @get:Internal
    @get:Option(option = "stage-asset", description = "Also download this GitHub asset into --directory on non-match")
    abstract val stageAsset: Property<String>

    @get:Internal
    @get:Option(option = "export-match", description = "Append a verified match to GITHUB_ENV")
    abstract val exportMatch: Property<Boolean>

    @get:Internal
    internal abstract val tag: Property<String>

    @get:Internal
    internal abstract val decide: Property<Boolean>

    @get:Internal
    internal abstract val checkout: DirectoryProperty

    enum class Reports { LOG, ALL }

    @get:Internal
    internal abstract val run: Property<ReleaseRun>

    @TaskAction
    fun start() {
        val saved = directory.orNull?.asFile
        val extra = stageAsset.orNull
        if (extra != null) {
            require(github.getOrElse(false) && saved != null) { "--stage-asset requires --github and --directory" }
            require(extra.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]*"))) { "Expected a single GitHub asset name" }
        }
        val source = if (github.getOrElse(false)) {
            GitHubRelease(tag.get(), checkout.get().asFile, saved)
        } else {
            requireNotNull(saved) { "Specify --directory or --github" }
            ReleaseSource { saved.resolve(it) }
        }
        val requested = reports.getOrElse(Reports.LOG)
        run.get().request = if (decide.get()) {
            require(source is GitHubRelease && !exportMatch.getOrElse(false)) {
                "fingerprintReleaseDecision requires --github without --export-match"
            }
            ReleaseRequest(source.verified(), requested, false, extra, tag.get())
        } else {
            ReleaseRequest(source, requested, exportMatch.getOrElse(false), extra, null)
        }
    }
}

internal abstract class ReleaseRun : BuildService<BuildServiceParameters.None> {
    var request: ReleaseRequest? = null
    var current: CurrentFiles? = null

    fun compare() {
        request?.compare(current)
    }
}

internal data class CurrentFiles(val digest: File, val log: File, val projects: File, val publications: File?, val replays: Set<File>)

internal class ReleaseRequest(
    private val source: ReleaseSource,
    private val reports: CompareReleaseTask.Reports,
    private val exportMatch: Boolean,
    private val extra: String?,
    private val decisionTag: String?,
) {
    private val requested = mutableMapOf<String, File?>()

    private fun read(name: String): File? {
        if (name !in requested) requested[name] = source.read(name)
        return requested[name]
    }

    fun compare(current: CurrentFiles?) {
        val outcome = if (decisionTag != null) {
            val candidate = requireNotNull(current) { "Cannot compare release. Restore the failed fingerprint producers and retry." }
            val previous = CurrentFiles(
                requireNotNull(read("aggregate-fingerprint.txt")),
                requireNotNull(read("aggregate-fingerprint-manifest.log")),
                requireNotNull(read("project-fingerprints.tsv")),
                requireNotNull(read("publication-fingerprints.tsv")),
                emptySet(),
            )
            if (candidate.matches(previous, decisionTag)) Outcome.MATCH else Outcome.DIFFERENCE
        } else {
            compareDigest(read("aggregate-fingerprint.txt"), current?.digest)
        }
        println("Release fingerprint ${outcome.name.lowercase()}")
        if (outcome == Outcome.MATCH) {
            if (exportMatch) appendMatch()
            if (decisionTag != null) exportDecision("unchanged")
            return
        }
        if (outcome == Outcome.UNAVAILABLE) println("aggregate-fingerprint.txt requires two distinct, readable SHA-256 files")
        explain("Log", "aggregate-fingerprint-manifest.log", current?.log, ::logChanges)
        if (reports == CompareReleaseTask.Reports.ALL) {
            explain("Project", "project-fingerprints.tsv", current?.projects) { before, after -> compareProjects(after, before) }
            explain("Publication", "publication-fingerprints.tsv", current?.publications, ::comparePublications)
        }
        extra?.let(::read)
        if (decisionTag != null) exportDecision("changed")
    }

    private fun explain(label: String, name: String, current: File?, compare: (List<String>, List<String>) -> String) {
        val previous = read(name)
        try {
            require(previous != null && previous.isFile) { "missing baseline" }
            require(current != null && current.isFile) { "missing current file" }
            require(!Files.isSameFile(previous.toPath(), current.toPath())) { "baseline is the current file" }
            println(compare(Files.readAllLines(previous.toPath()), Files.readAllLines(current.toPath())))
        } catch (failure: IllegalArgumentException) {
            println("$label comparison unavailable ($name): ${failure.message}")
        } catch (_: IOException) {
            println("$label comparison unavailable ($name): unreadable file")
        }
    }
}

private enum class Outcome { MATCH, DIFFERENCE, UNAVAILABLE }

private fun compareDigest(previous: File?, current: File?): Outcome {
    if (previous == null || current == null) return Outcome.UNAVAILABLE
    return try {
        if (Files.isSameFile(previous.toPath(), current.toPath())) return Outcome.UNAVAILABLE
        val saved = previous.releaseDigest() ?: return Outcome.UNAVAILABLE
        val candidate = current.releaseDigest() ?: return Outcome.UNAVAILABLE
        if (saved == candidate) Outcome.MATCH else Outcome.DIFFERENCE
    } catch (_: IOException) {
        Outcome.UNAVAILABLE
    }
}

internal fun File.releaseDigest() = Files.readString(toPath()).trim().takeIf { it.matches(Regex("[0-9a-f]{64}")) }

private fun appendMatch() {
    val env = requireNotNull(System.getenv("GITHUB_ENV")) { "--export-match requires GITHUB_ENV" }
    File(env).appendText("FINGERPRINT_MATCHES_PREVIOUS=true\n")
}

private fun logChanges(before: List<String>, after: List<String>): String {
    val removed = before.unmatched(after).map { "-$it" }
    val added = after.unmatched(before).map { "+$it" }
    return (removed + added).joinToString("\n").ifEmpty { "Log entries unchanged" }
}

private fun List<String>.unmatched(other: List<String>): List<String> {
    val counts = other.groupingBy { it }.eachCount().toMutableMap()
    return filter { line -> counts.merge(line, -1, Int::plus)!! < 0 }
}
