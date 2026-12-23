package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.internal.releaseVersions
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class GeneratePublicationVersions : DefaultTask() {
    @get:Input
    abstract val release: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val plan: RegularFileProperty

    @get:OutputFile
    abstract val record: RegularFileProperty

    @get:OutputFile
    abstract val summary: RegularFileProperty

    @TaskAction
    fun generate() {
        val current = release.get()
        val inventory = manifest.get().asFile
        val versions = publicationAssignment(plan.get().asFile, inventory, current).releaseVersions(current)
        record.get().asFile.writeText(versions.record())
        summary.get().asFile.writeText(versions.summary())
    }
}

internal val dashboard = Publication(Channel.Portal, "com.zegreatrob.tools.dashboard-test-summary")
