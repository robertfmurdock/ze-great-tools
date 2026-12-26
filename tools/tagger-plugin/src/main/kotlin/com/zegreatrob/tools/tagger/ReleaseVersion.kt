package com.zegreatrob.tools.tagger

import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.tagger.core.TaggerCore
import com.zegreatrob.tools.tagger.core.isOnReleaseBranch
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Checks the current branch and release version without producing files")
abstract class ReleaseVersion : DefaultTask() {
    @get:Internal
    abstract val workingDirectory: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val gitDirectory: DirectoryProperty

    @get:Input
    @get:Optional
    abstract val releaseBranch: Property<String>

    @get:Input
    abstract val showCommands: Property<Boolean>

    /** Legacy eager assignment. Prefer versionProperty.set(provider) for lazy configuration. */
    @get:Internal
    lateinit var version: String

    @get:Input
    val versionProperty: Property<String> = project.objects.property(String::class.java)
        .convention(project.provider { version })

    private fun isSnapshot() = versionProperty.get().contains("SNAPSHOT")

    @TaskAction
    fun execute() {
        val branch = releaseBranch.orNull
            ?: throw GradleException("Please configure the tagger release branch.")
        val commandLogger = if (showCommands.get()) {
            { command: String -> logger.lifecycle(command) }
        } else {
            null
        }
        val core = TaggerCore(GitAdapter(workingDirectory.get().asFile.absolutePath, commandLogger = commandLogger))
        if (core.isOnReleaseBranch(branch) && isSnapshot()) {
            throw GradleException("Cannot release a snapshot")
        }
    }
}
