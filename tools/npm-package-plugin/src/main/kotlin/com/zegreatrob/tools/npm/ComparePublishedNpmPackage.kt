package com.zegreatrob.tools.npm

import com.fasterxml.jackson.databind.ObjectMapper
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.nio.file.Files

@DisableCachingByDefault(because = "The registry may change between invocations")
abstract class ComparePublishedNpmPackage : DefaultTask() {
    @get:Input abstract val packageName: Property<String>

    @get:Input abstract val registry: Property<String>

    @get:Input internal abstract val releaseVersion: Property<String>

    @get:OutputFile abstract val comparison: RegularFileProperty

    // Clear the prior selection even when the candidate file has disappeared.
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    internal abstract val candidate: RegularFileProperty

    @get:Input internal abstract val excludedFields: SetProperty<String>

    @TaskAction
    fun compare() {
        val report = comparison.get().asFile
        Files.deleteIfExists(report.toPath())
        val result = NpmRegistry(registry.get()).compare(
            packageName.get(),
            releaseVersion.get(),
            candidate.get().asFile.readBytes(),
            excludedFields.get(),
        )
        ObjectMapper().writeValue(report, result)
        logger.lifecycle("Selected npm package: ${result.packageName}@${result.selected}, changes: ${result.changes}")
    }
}
