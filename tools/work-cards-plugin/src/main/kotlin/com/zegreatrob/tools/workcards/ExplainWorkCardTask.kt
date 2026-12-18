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
abstract class ExplainWorkCardTask : DefaultTask() {
    @get:Input
    @get:Optional
    @get:Option(option = "card", description = "Work card ID to explain")
    abstract val cardId: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "section", description = "Show only the named heading and its subsections")
    abstract val section: Property<String>

    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    abstract val activeDirectory: Property<String>

    @get:Input
    abstract val archivedDirectory: Property<String>

    @TaskAction
    fun explain() {
        val input = cardId.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException("Supply a work card ID, for example --card=TOOL-65.")
        try {
            logger.quiet(layout().explainWorkCard(input, section.orNull))
        } catch (failure: IllegalArgumentException) {
            throw GradleException(failure.message.orEmpty(), failure)
        }
    }

    private fun layout() = WorkCardLayout(
        workspace = workspace.get().asFile,
        activeDirectory = activeDirectory.get(),
        archivedDirectory = archivedDirectory.get(),
    )
}
