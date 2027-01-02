package com.zegreatrob.tools.fingerprint

import com.zegreatrob.tools.publicationContribution
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.security.MessageDigest

@CacheableTask
abstract class AggregateFingerprintsTask : DefaultTask() {

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val publicationManifest: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val includedFingerprints: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val localFingerprint: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val includedManifests: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val localManifest: RegularFileProperty

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @get:OutputFile
    abstract val outputManifestFile: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val projectManifests: ConfigurableFileCollection

    @get:Input
    abstract val projectVersion: Property<String>

    @get:Input
    abstract val targetSelection: Property<String>

    @get:OutputFile
    abstract val projectManifest: RegularFileProperty

    @get:Input
    internal abstract val warningsAsErrors: Property<Boolean>

    @get:Input
    internal abstract val configurationWarnings: ListProperty<String>

    init {
        warningsAsErrors.convention(false)
        configurationWarnings.convention(emptyList())
    }

    @TaskAction
    fun execute() {
        FingerprintWarnings.reporting(warningsAsErrors.get(), logger) { configurationWarnings.get().forEach(it::report) }
        writeAggregateFingerprint()
        writeMergedManifest()
        projectManifest.get().asFile.writeToFile(mergeProjectManifests())
    }

    private fun mergeProjectManifests(): String {
        val files = projectManifests.files
        if (files.any { !it.isFile }) return "incomplete\n"
        val header = row("fingerprint-v1", projectVersion.get(), targetSelection.get())
        val rows = files.flatMap { it.readLines() }.sorted()
        return (listOf(header) + rows).joinToString("\n", postfix = "\n")
    }

    private fun writeAggregateFingerprint() {
        val hash = computeAggregateHash()
        outputFile.get().asFile.writeToFile(hash)
    }

    private fun computeAggregateHash(): String {
        val allFingerprintFiles = includedFingerprints.files + localFingerprint.get().asFile
        val hashes = allFingerprintFiles.filter { it.exists() }.map { it.readText().trim() }
        val contribution = if (publicationManifest.isPresent) publicationManifest.publicationContribution(projectVersion.get(), targetSelection.get()) else null
        return aggregateHash(hashes, contribution)
    }

    private fun writeMergedManifest() {
        val merged = mergeManifestFiles()
        outputManifestFile.get().asFile.writeToFile(merged)
    }

    private fun mergeManifestFiles(): String = buildString {
        val allManifestFiles = (includedManifests.files + localManifest.get().asFile).filter { it.exists() }.sortedBy { it.invariantSeparatorsPath }
        allManifestFiles.forEachIndexed { index, file ->
            if (index > 0) append('\n')
            append(file.readText().trimEnd())
        }
        append('\n')
    }
}

internal fun aggregateHash(hashes: List<String>, contribution: String?): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(hashes.sorted().joinToString("|").toByteArray())
    if (contribution != null) digest.update("\n$contribution".toByteArray())
    return digest.digest().toHex()
}
