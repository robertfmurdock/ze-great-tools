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
abstract class FindWorkCardReferencesTask : DefaultTask() {
    @get:Input
    @get:Optional
    @get:Option(option = "card", description = "Work card ID to find references to")
    abstract val cardId: Property<String>

    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    abstract val activeDirectory: Property<String>

    @get:Input
    abstract val archivedDirectory: Property<String>

    @TaskAction
    fun findReferences() {
        val input = cardId.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException("Supply a work card ID, for example --card=TOOL-65.")
        val layout = WorkCardLayout(workspace.get().asFile, activeDirectory.get(), archivedDirectory.get())
        when (val lookup = layout.findWorkCard(input)) {
            is WorkCardLookup.Found -> logger.quiet(layout.incomingReferences(lookup.card).toText())
            is WorkCardLookup.Failure -> throw GradleException(lookup.message)
        }
    }
}
