package com.zegreatrob.tools.npm

import com.fasterxml.jackson.databind.ObjectMapper
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

class NpmPackagePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val output = project.layout.buildDirectory.dir("npm")
        val local = project.tasks.register("compareNpmPackages", CompareNpmPackages::class.java) { task ->
            task.group = "verification"
            task.description = "Generate a local npm package manifest and optionally compare it with a baseline"
            task.manifest.convention(output.map { it.file("manifest.json") })
            task.changes.convention(output.map { it.file("changes.json") })
        }
        val comparison = project.tasks.register("comparePublishedNpmPackage", ComparePublishedNpmPackage::class.java) { task ->
            task.group = "verification"
            task.description = "Compare a checked npm package with the exact version behind latest without publishing"
            task.candidate.set(local.get().candidate)
            task.excludedFields.set(local.get().excludedFields)
            task.releaseVersion.convention(project.version.toString())
            task.registry.convention(PUBLIC_NPM)
            task.comparison.convention(output.map { it.file("comparison.json") })
            task.outputs.upToDateWhen { false }
        }
        project.tasks.register("deliverNpmPackage", DeliverNpmPackage::class.java) { task ->
            val source = comparison.get()
            task.group = "publishing"
            task.description = "Verify npm delivery or publish an approved tarball with explicit authorization"
            task.packageName.set(source.packageName)
            task.releaseVersion.set(source.releaseVersion)
            task.registry.set(source.registry)
            task.candidate.set(source.candidate)
            task.excludedFields.set(source.excludedFields)
            task.operation.convention(NpmOperation.VERIFY)
            task.deliveredVersion.convention(output.map { it.file("delivered-version.txt") })
            task.outputs.upToDateWhen { false }
        }
    }
}

@CacheableTask
abstract class CompareNpmPackages : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val candidate: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val baseline: RegularFileProperty

    /** Additional top-level package.json keys ignored alongside version. */
    @get:Input
    abstract val excludedFields: SetProperty<String>

    @get:OutputFile
    abstract val manifest: RegularFileProperty

    @get:OutputFile
    abstract val changes: RegularFileProperty

    @TaskAction
    fun compare() {
        val ignored = excludedFields.get() + "version"
        val current = candidate.get().asFile.packageManifest(ignored)
        val previous = baseline.orNull?.asFile?.packageManifest(ignored)
        val paths = previous?.let { changedPaths(it, current) }
        val json = ObjectMapper()
        json.writeValue(manifest.get().asFile, current)
        json.writeValue(changes.get().asFile, paths)
        if (paths != null) logger.lifecycle("Changed npm paths: ${json.writeValueAsString(paths)}")
    }
}

internal fun changedPaths(previous: Map<String, PackageFile>, current: Map<String, PackageFile>) = (previous.keys + current.keys).filter { path -> current[path] != previous[path] }.sorted()
