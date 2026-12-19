package com.zegreatrob.tools.plugins

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.IOException

@CacheableTask
abstract class GeneratePublicationVersions : DefaultTask() {
    @get:Input
    abstract val release: Property<String>

    @get:Input
    abstract val toolsPaused: Property<Boolean>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:Optional
    @get:Input
    abstract val previousRelease: Property<String>

    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val previousRecord: RegularFileProperty

    @get:OutputFile
    abstract val record: RegularFileProperty

    @get:OutputFile
    abstract val summary: RegularFileProperty

    @TaskAction
    fun generate() {
        val current = release.get()
        val tools = toolsPublications(current, manifest.get().asFile.readLines())
        val dashboard = Publication(Channel.Portal, "com.zegreatrob.tools.dashboard-test-summary")
        val paused = toolsPaused.get()
        val versions = publicationVersions(current, tools + dashboard, previous()) { !paused || it == dashboard }
        record.get().asFile.writeText(versions.record())
        summary.get().asFile.writeText(versions.summary())
    }

    private fun previous(): PublicationVersions? {
        val expected = previousRelease.orNull ?: return null
        val file = previousRecord.orNull?.asFile ?: return null
        val previous = try {
            readVersions(expected, file.readText())
        } catch (_: IOException) {
            null
        }
        if (previous == null) logger.warn("Publication versions unavailable for $expected")
        return previous
    }
}

private fun toolsPublications(release: String, lines: List<String>) = buildSet {
    val header = lines.first().split('\t')
    require(header.size == 4 && header[0] == "publication-fingerprints-v1" && header[1] == release && header[3] == "complete")
    lines.drop(1).forEach { line ->
        val fields = line.split('\t')
        require(fields.size == 10 && fields[5] == release)
        val group = fields[3]
        val artifact = fields[4]
        add(Publication(Channel.Central, "$group:$artifact"))
        if (artifact == "$group.gradle.plugin") add(Publication(Channel.Portal, group))
    }
    require(isNotEmpty()) { "Empty Tools publication manifest" }
}
