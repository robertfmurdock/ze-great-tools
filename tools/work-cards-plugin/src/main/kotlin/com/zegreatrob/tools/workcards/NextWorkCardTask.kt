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
import org.gradle.api.tasks.options.Option

@UntrackedTask(because = "The task prints to the console")
abstract class NextWorkCardTask : DefaultTask() {
    @get:Input
    @get:Optional
    @get:Option(option = "prefix", description = "Card prefix of ASCII letters, for example TOOL")
    abstract val prefix: Property<String>

    @get:Internal abstract val workspace: DirectoryProperty

    @get:Input abstract val activeDirectory: Property<String>

    @get:Input abstract val archivedDirectory: Property<String>

    @TaskAction
    fun suggest() {
        val input = prefix.orNull ?: throw GradleException("Supply a work card prefix, for example --prefix=TOOL.")
        val layout = WorkCardLayout(workspace.get().asFile, activeDirectory.get(), archivedDirectory.get())
        logger.quiet(layout.suggestNextWorkCardId(input))
    }
}
