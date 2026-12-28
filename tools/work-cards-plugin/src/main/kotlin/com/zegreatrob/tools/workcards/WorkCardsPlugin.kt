package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.skills.includeToolSkill
import org.gradle.api.Plugin
import org.gradle.api.Project

class WorkCardsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.includeToolSkill("work-cards", ::gradleWorkCardsSkill)
        val extension = project.extensions.create("workCards", WorkCardsExtension::class.java).apply {
            activeDirectory.convention(WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY)
            archivedDirectory.convention(WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY)
            warningsAsErrors.convention(false)
        }
        project.tasks.withType(WorkCardsTask::class.java).configureEach { task ->
            task.warningsAsErrors.convention(extension.warningsAsErrors)
            // Registered after the task's own actions exist, so it runs before them.
            task.doFirst { (it as WorkCardsTask).reportConfigurationWarnings() }
        }
        project.tasks.register("installWorkCardsSkill", InstallWorkCardsSkillTask::class.java) { task ->
            task.group = "help"
            task.description = "Installs the Work Cards agent skill in this project."
            task.target.convention("agents")
            task.force.convention(false)
            task.workspace.set(project.layout.projectDirectory)
        }
        project.tasks.register("showWorkCardsSkill", ShowWorkCardsSkillTask::class.java) { task ->
            task.group = "help"
            task.description = "Prints a SKILL.md for agents using the Work Cards Gradle tasks."
        }
        project.tasks.register("showWorkCardExample", ShowWorkCardExampleTask::class.java) { task ->
            task.group = "help"
            task.description = "Prints the example work card for this workspace."
            task.workspace.set(project.layout.projectDirectory)
            task.exampleFile.set(extension.exampleFile)
        }
        project.tasks.register("explainWorkCard", ExplainWorkCardTask::class.java) { task ->
            task.group = "help"
            task.description = "Prints a work card and its local references. Use --card=TOOL-65."
            task.workspace.set(project.layout.projectDirectory)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
        }
        project.tasks.register("findWorkCardReferences", FindWorkCardReferencesTask::class.java) { task ->
            task.group = "help"
            task.description = "Finds incoming Markdown links to a work card. Use --card=TOOL-65."
            task.workspace.set(project.layout.projectDirectory)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
        }
        val checkWorkCards = project.tasks.register("checkWorkCards", CheckWorkCardsTask::class.java) { task ->
            task.group = "verification"
            task.description = "Reports missing work card fields according to configured rules."
            task.json.convention(false)
            task.workspace.set(project.layout.projectDirectory)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
            task.fields.set(extension.fields)
            task.rules.set(extension.rules)
        }
        project.pluginManager.withPlugin("lifecycle-base") {
            project.tasks.named("check").configure { check ->
                check.dependsOn(extension.rules.map { if (it.isEmpty()) emptyList() else listOf(checkWorkCards) })
            }
        }
        project.tasks.register("listWorkCards", ListWorkCardsTask::class.java) { task ->
            task.group = "help"
            task.description = "Lists work cards as Markdown with workspace-relative path links."
            task.status.convention(WorkCardListStatus.ACTIVE)
            task.workspace.set(project.layout.projectDirectory)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
            task.fields.set(extension.fields)
        }
        project.tasks.register("nextWorkCardId", NextWorkCardTask::class.java) { task ->
            task.group = "help"
            task.description = "Suggests the next work card ID without reserving it. Use --prefix=TOOL."
            task.workspace.set(project.layout.projectDirectory)
            task.activeDirectory.set(extension.activeDirectory)
            task.archivedDirectory.set(extension.archivedDirectory)
        }
    }
}
