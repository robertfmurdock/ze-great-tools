@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

@UntrackedTask(because = "The task prints to the console")
abstract class ShowWorkCardExampleTask : DefaultTask() {
    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    @get:Optional
    abstract val exampleFile: Property<String>

    @TaskAction
    fun show() {
        try {
            logger.quiet(workCardExample(workspace.get().asFile, exampleFile.orNull))
        } catch (failure: IllegalArgumentException) {
            throw GradleException(failure.message.orEmpty(), failure)
        }
    }
}
