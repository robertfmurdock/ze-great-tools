package com.zegreatrob.tools.workcards

import org.gradle.api.DefaultTask
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

@UntrackedTask(because = "The task prints to the console")
abstract class ShowWorkCardsSkillTask : DefaultTask() {
    @TaskAction
    fun show() {
        logger.quiet(gradleWorkCardsSkill())
    }
}

fun gradleWorkCardsSkill(): String = workCardsSkill(
    explain = command("explainWorkCard --card=ART-7"),
    section = command("explainWorkCard --card=ART-7 --section=Goal"),
    references = command("findWorkCardReferences --card=ART-7"),
    list = command("listWorkCards"),
    archived = command("listWorkCards --card-status=archived"),
    recent = command("listWorkCards --card-status=archived --sort=entered"),
    filter = command("listWorkCards --filter-field=size --filter-value=S"),
    next = command("nextWorkCardId --prefix=ART"),
    example = command("showWorkCardExample"),
)

private fun command(task: String) = "./gradlew $task -q --console=plain"
