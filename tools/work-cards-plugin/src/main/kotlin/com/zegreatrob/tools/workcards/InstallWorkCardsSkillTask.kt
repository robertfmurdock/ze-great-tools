@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option

@UntrackedTask(because = "Each install must inspect the current project file before writing")
abstract class InstallWorkCardsSkillTask : DefaultTask() {
    @get:Internal
    abstract val workspace: DirectoryProperty

    @get:Input
    @get:Option(option = "target", description = "Skill directory or preset (agents or claude)")
    abstract val target: Property<String>

    @get:Input
    @get:Option(option = "force", description = "Replace differing skill content.")
    abstract val force: Property<Boolean>

    @TaskAction
    fun install() {
        logger.quiet(installWorkCardsSkill(workspace.get().asFile, gradleWorkCardsSkill() + "\n", target.get(), force.get()))
    }
}
