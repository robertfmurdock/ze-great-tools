package com.zegreatrob.tools.workcards

import org.gradle.api.Plugin
import org.gradle.api.Project

class WorkCardsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create("workCards", WorkCardsExtension::class.java).apply {
            activeDirectory.convention(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
            archivedDirectory.convention(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)
        }
        project.tasks.register("explainWorkCard", ExplainWorkCardTask::class.java) { task ->
            task.group = "help"
            task.description = "Prints a work card and its local references. Use -Pcard=TOOL-65."
            task.cardId.set(project.providers.gradleProperty("card"))
            task.workspace.set(project.layout.projectDirectory)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
        }
        project.tasks.register("listWorkCards", ListWorkCardsTask::class.java) { task ->
            task.group = "help"
            task.description = "Lists work cards as Markdown with workspace-relative path links."
            task.status.convention(WorkCardListStatus.ACTIVE)
            task.workspace.set(project.layout.projectDirectory)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
        }
    }
}
