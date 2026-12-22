package com.zegreatrob.tools

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File

fun Project.planSelectivePublication(builds: List<String>, previous: File, repository: File, uniformVersion: String? = null) {
    require(builds.isNotEmpty() && "plan" !in builds) { "Select included builds with names distinct from plan.tsv" }
    tasks.register("planSelectivePublication", PlanSelectivePublication::class.java) { task ->
        task.group = "publishing"
        task.description = "Plan local Maven additions from included build inventories"
        task.previous.set(previous)
        task.repository.set(repository)
        task.uniformVersion.set(uniformVersion)
        task.output.set(layout.buildDirectory.dir("selective"))
        builds.forEach {
            task.roots.put(it, gradle.includedBuild(it).projectDir.absolutePath)
            task.inventories.from(includedPublicationManifest(it))
        }
        // Generated descriptors and repository availability must be checked even on replay.
        task.outputs.upToDateWhen { false }
    }
}

@DisableCachingByDefault(because = "Checks the live staging repository")
abstract class PlanSelectivePublication : DefaultTask() {
    @get:Input abstract val roots: MapProperty<String, String>

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val previous: DirectoryProperty

    @get:Internal abstract val repository: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inventories: ConfigurableFileCollection

    @get:OutputDirectory abstract val output: DirectoryProperty

    @get:Optional @get:Input
    abstract val uniformVersion: Property<String>

    @get:Input
    @get:Option(option = "candidate", description = "Fresh Maven version")
    abstract val candidate: Property<String>

    @TaskAction
    fun plan() {
        val destination = output.get().asFile
        val baseline = previous.get().asFile
        require(destination.canonicalFile != baseline.canonicalFile)
        val plan = destination.resolve("plan.tsv")
        plan.delete()
        val inputs = roots.get().mapValues { (_, path) -> inventories.files.single { it.parentFile.parentFile == File(path) } }
        val (assignments, prerequisites) = planFromInventories(inputs, baseline, uniformVersion.orNull, candidate.get(), repository.get().asFile)
        inputs.forEach { (name, file) -> file.copyTo(destination.resolve("$name.tsv"), overwrite = true) }
        destination.resolve("prerequisites.txt").writeText(prerequisites.joinToString("\n"))
        plan.writeDecisions(assignments)
    }
}
