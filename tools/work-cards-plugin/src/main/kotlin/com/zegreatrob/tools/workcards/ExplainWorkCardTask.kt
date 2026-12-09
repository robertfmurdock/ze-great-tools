package com.zegreatrob.tools.workcards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

@UntrackedTask(because = "The task prints to the console")
abstract class ExplainWorkCardTask : DefaultTask() {
    @get:Input
    @get:Optional
    abstract val cardId: Property<String>

    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    abstract val activeDirectory: Property<String>

    @get:Input
    abstract val archivedDirectory: Property<String>

    @get:Input
    abstract val idPrefix: Property<String>

    @get:Input
    abstract val idAliases: SetProperty<String>

    @get:Input
    @get:Optional
    abstract val guidance: Property<String>

    @TaskAction
    fun explain() {
        val input = cardId.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException("Supply a work card ID, for example -Pcard=${idPrefix.get()}-65.")
        when (val lookup = layout().findWorkCard(input)) {
            is WorkCardLookup.Found -> logger.quiet(lookup.card.toText(guidance.orNull))
            is WorkCardLookup.Failure -> throw GradleException(lookup.message)
        }
    }

    private fun layout() = WorkCardLayout(
        workspace = workspace.get().asFile,
        activeDirectory = activeDirectory.get(),
        archivedDirectory = archivedDirectory.get(),
        idPrefix = idPrefix.get(),
        idAliases = idAliases.get(),
    )
}
