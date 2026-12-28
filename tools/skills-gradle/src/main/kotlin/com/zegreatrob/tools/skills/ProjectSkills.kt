package com.zegreatrob.tools.skills

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.workcards.installWorkCardsSkill
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option

private const val INSTALL = "installToolsSkills"

class ProjectSkills : Plugin<Project> {
    override fun apply(project: Project) {
        project.tasks.register(INSTALL, InstallToolsSkills::class.java) { task ->
            task.group = "help"
            task.description = "Install agent skills supplied by Tools plugins applied in this project."
            task.workspace.set(project.layout.projectDirectory)
            task.target.convention("agents")
            task.force.convention(false)
        }
    }
}

fun Project.includeToolSkill(name: String, markdown: () -> String) {
    plugins.apply(ProjectSkills::class.java)
    tasks.named(INSTALL, InstallToolsSkills::class.java).configure { task ->
        task.skills.put(name, markdown())
    }
}

fun Project.registerToolSkill(name: String, markdown: () -> String) {
    includeToolSkill(name, markdown)
    tasks.register("show${name.replaceFirstChar { it.uppercase() }}Skill", ShowToolSkill::class.java) { task ->
        task.group = "help"
        task.description = "Print a SKILL.md for agents using the $name Gradle tasks."
        task.markdown.set(markdown())
    }
}

@UntrackedTask(because = "Prints the skill to the console")
abstract class ShowToolSkill : DefaultTask() {
    @get:Input
    abstract val markdown: Property<String>

    @TaskAction
    fun show() = logger.quiet(markdown.get())
}

@UntrackedTask(because = "Check for local edits before every explicit installation")
abstract class InstallToolsSkills : DefaultTask() {
    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    abstract val skills: MapProperty<String, String>

    @get:Input
    @get:Option(option = "target", description = "Skills parent directory or preset (agents or claude)")
    abstract val target: Property<String>

    @get:Input
    @get:Option(option = "force", description = "Replace differing skills after review")
    abstract val force: Property<Boolean>

    @OptIn(InternalToolsApi::class)
    @TaskAction
    fun install() {
        val directory = when (val location = target.get()) {
            "agents" -> ".agents/skills"
            "claude" -> ".claude/skills"
            else -> location.trimEnd('/')
        }
        val failures = skills.get().toSortedMap().mapNotNull { (name, markdown) ->
            try {
                logger.quiet(installWorkCardsSkill(workspace.get().asFile, markdown + "\n", "$directory/$name", force.get()))
                null
            } catch (failure: IllegalArgumentException) {
                failure.message ?: failure.toString()
            }
        }
        if (failures.isNotEmpty()) throw GradleException(failures.joinToString("\n"))
    }
}
