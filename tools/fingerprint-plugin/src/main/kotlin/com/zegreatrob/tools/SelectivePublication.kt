package com.zegreatrob.tools

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.nio.file.Files

fun Project.planSelectivePublication(builds: List<String>, previous: File, repository: File, uniformVersion: String? = null) = registerPublicationPlan(builds, previous, repository, uniformVersion, null, null)

internal fun Project.registerPublicationPlan(
    builds: List<String>,
    previous: File,
    repository: File,
    uniformVersion: String?,
    destinations: Map<String, File>?,
    githubTag: String?,
) {
    require(destinations == null || destinations.isNotEmpty()) { "Specify required delivery destinations" }
    require(builds.isNotEmpty() && "plan" !in builds) { "Select included builds with names distinct from plan.tsv" }
    val keyring = gradle.startParameter.deliveryKeyring()
    require(keyring == null || destinations != null) { "Signed delivery requires destinations" }
    val destination = layout.buildDirectory.dir("selective")
    if (gradle.startParameter.taskNames.requests(PLAN)) destination.get().asFile.invalidatePlan(previous)
    fun InventoryTask.configureInventories() {
        group = "publishing"
        builds.forEach {
            roots.put(it, gradle.includedBuild(it).projectDir.absolutePath)
            inventories.from(includedPublicationManifest(it))
        }
    }
    tasks.register("captureUniformRelease", CaptureUniformRelease::class.java) { task ->
        task.configureInventories()
        task.description = "Capture comparison inventories at a verified uniform version"
        task.record.set(layout.buildDirectory.file("uniform.record"))
        if (destinations != null) {
            val proof = layout.buildDirectory.file("delivery.tsv")
            task.outputs.file(proof)
            task.outputs.upToDateWhen { false }
            task.doFirst { Files.deleteIfExists(proof.get().asFile.toPath()) }
            task.doLast { task.record.get().asFile.recordDelivery(repository, destinations, keyring) }
        }
    }
    if (githubTag != null) {
        tasks.register("exportSelectiveComparison", ExportSelectiveComparison::class.java) { task ->
            task.group = "publishing"
            task.description = "Export the published comparison version for a later GitHub Actions planning step"
            task.githubTag.set(githubTag)
            task.checkout.set(rootDir)
            task.environmentFile.set(providers.environmentVariable("GITHUB_ENV"))
        }
    }
    tasks.register(PLAN, PlanSelectivePublication::class.java) { task ->
        task.configureInventories()
        task.description = "Plan local Maven additions from included build inventories"
        task.deliveryKeyring.set(keyring)
        task.destinations.set(destinations?.mapValues { it.value.absolutePath })
        when {
            githubTag != null -> {
                task.githubTag.set(githubTag)
                val digest = providers.environmentVariable(RECORD_DIGEST)
                require(digest.isPresent || !providers.environmentVariable(COMPARISON_VERSION).isPresent) {
                    "Missing $RECORD_DIGEST for exported comparison version"
                }
                task.expectedRecordDigest.set(digest)
                task.checkout.set(rootDir)
                task.downloads.set(previous.parentFile)
            }

            destinations != null -> {
                task.releaseRecord.set(previous)
                task.inputs.file(previous.resolveSibling("delivery.tsv"))
            }

            previous.isFile -> task.releaseRecord.set(previous)

            else -> task.previous.set(previous)
        }
        task.repository.set(repository)
        task.uniformVersion.set(uniformVersion)
        task.output.set(destination)
        // Generated descriptors and repository availability must be checked even on replay.
        task.outputs.upToDateWhen { false }
    }
}

@DisableCachingByDefault(because = "Concrete tasks determine how the inventories are used")
abstract class InventoryTask : DefaultTask() {
    @get:Input abstract val roots: MapProperty<String, String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inventories: ConfigurableFileCollection

    protected fun manifests() = roots.get().mapValues { (_, path) -> inventories.files.single { it.parentFile.parentFile == File(path) } }
}

@DisableCachingByDefault(because = "Small local release snapshot")
abstract class CaptureUniformRelease : InventoryTask() {
    @get:OutputFile abstract val record: RegularFileProperty

    @get:Input
    @get:Option(option = "uniform-version", description = "Verified uniform Maven version")
    abstract val uniformVersion: Property<String>

    @TaskAction
    fun capture() {
        val output = record.get().asFile
        Files.deleteIfExists(output.toPath())
        val version = uniformVersion.get()
        val inputs = manifests()
        val assignments = inputs.flatMap { (name, file) ->
            val manifest = parseManifest(file.readLines(), name)
            require(manifest.version == version && manifest.publications.values.all { it.version == version }) { "Expected a uniform release at $version in $name" }
            manifest.publications.map { (id, publication) -> id to Assignment(publication.owner, version, PublicationAction.RETAIN, "uniform release") }
        }.toMap()
        output.writeReleaseRecord(version, assignments, inputs)
    }
}

private const val COMPARISON_VERSION = "FINGERPRINT_COMPARISON_VERSION"
private const val RECORD_DIGEST = "FINGERPRINT_RECORD_SHA256"

@DisableCachingByDefault(because = "Appends to the current GitHub Actions step environment")
abstract class ExportSelectiveComparison : DefaultTask() {
    @get:Input abstract val githubTag: Property<String>

    @get:Internal abstract val checkout: DirectoryProperty

    @get:Input abstract val environmentFile: Property<String>

    @TaskAction
    fun export() {
        val scratch = Files.createTempDirectory(temporaryDir.toPath(), "comparison-").toFile()
        try {
            val record = GitHubRelease(githubTag.get(), checkout.get().asFile, scratch).publishedComparisonRecord()
            val version = record.readReleaseRecord().sharedComparisonVersion()
            File(environmentFile.get()).appendText("\n$COMPARISON_VERSION=$version\n$RECORD_DIGEST=${record.fileDigest()}\n")
        } finally {
            scratch.deleteRecursively()
        }
    }
}

@DisableCachingByDefault(because = "Checks the live staging repository")
abstract class PlanSelectivePublication : InventoryTask() {
    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val previous: DirectoryProperty

    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val releaseRecord: RegularFileProperty

    @get:Optional @get:Input
    abstract val destinations: MapProperty<String, String>

    @get:Optional @get:Input
    abstract val githubTag: Property<String>

    @get:Internal abstract val checkout: DirectoryProperty

    @get:Optional @get:Input
    abstract val expectedRecordDigest: Property<String>

    @get:Optional @get:OutputDirectory
    abstract val downloads: DirectoryProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val deliveryKeyring: RegularFileProperty

    @get:Internal abstract val repository: DirectoryProperty

    @get:OutputDirectory abstract val output: DirectoryProperty

    @get:Optional @get:Input
    abstract val uniformVersion: Property<String>

    @get:Input
    @get:Option(option = "candidate", description = "Fresh Maven version")
    abstract val candidate: Property<String>

    private fun download(tag: String, baseline: File) {
        val scratch = Files.createTempDirectory(temporaryDir.toPath(), "release-").toFile()
        try {
            val record = GitHubRelease(tag, checkout.get().asFile, scratch).publishedRecord()
            expectedRecordDigest.orNull?.let { expected ->
                require(record.fileDigest() == expected) { "Published release record changed after comparison export" }
            }
            scratch.resolve("delivery.tsv").copyTo(baseline.resolveSibling("delivery.tsv"), overwrite = true)
            record.copyTo(baseline, overwrite = true)
        } finally {
            scratch.deleteRecursively()
        }
    }

    @TaskAction
    fun plan() {
        val destination = output.get().asFile
        val baseline = listOfNotNull(previous.orNull?.asFile, releaseRecord.orNull?.asFile, downloads.orNull?.file("release.record")?.asFile).single()
        destination.invalidatePlan(baseline)
        githubTag.orNull?.let { download(it, baseline) }
        val inputs = manifests()
        val required = destinations.orNull?.takeIf { it.isNotEmpty() }?.mapValues { File(it.value) }
        val (assignments, prerequisites) = planFromInventories(
            inputs,
            baseline,
            uniformVersion.orNull,
            candidate.get(),
            repository.get().asFile,
            required,
            deliveryKeyring.orNull?.asFile,
        )
        inputs.forEach { (name, file) -> file.copyTo(destination.resolve("$name.tsv"), overwrite = true) }
        destination.resolve("prerequisites.txt").writeText(prerequisites.joinToString("\n"))
        destination.resolve("release.record").writeReleaseRecord(candidate.get(), assignments, inputs)
        destination.resolve("plan.tsv").writeDecisions(assignments)
    }
}

private fun File.invalidatePlan(baseline: File) {
    require(!baseline.canonicalFile.startsWith(canonicalFile)) { "Keep the previous release outside $this" }
    Files.deleteIfExists(resolve("delivery.tsv").toPath())
    Files.deleteIfExists(resolve("plan.tsv").toPath())
    Files.deleteIfExists(resolve("release.record").toPath())
}
