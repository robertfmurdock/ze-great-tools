package com.zegreatrob.tools.workcards

import org.gradle.api.Plugin
import org.gradle.api.Project

class WorkCardsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create("workCards", WorkCardsExtension::class.java).apply {
            workspace.convention(project.layout.projectDirectory)
            activeDirectory.convention(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
            archivedDirectory.convention(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)
            idPrefix.convention(WorkCardLayout.DEFAULT_ID_PREFIX)
        }
        project.tasks.register("explainWorkCard", ExplainWorkCardTask::class.java) { task ->
            task.group = "help"
            task.description = "Prints a work card and its local references. Use -Pcard=<ID>."
            task.cardId.set(project.providers.gradleProperty("card"))
            task.workspace.set(extension.workspace)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
            task.idPrefix.set(extension.idPrefix)
            task.idAliases.set(extension.idAliases)
            task.guidance.set(extension.guidance)
        }
    }
}
