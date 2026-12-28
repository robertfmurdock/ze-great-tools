package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.InstallWorkCardsSkillTestSpec.Installation
import org.gradle.testkit.runner.TaskOutcome

class WorkCardsSkillFunctionalTest :
    InstallWorkCardsSkillTestSpec,
    RecentWorkSkillTestSpec {
    override fun configureCards(workspace: TestWorkspace, active: String, archived: String) {
        val build = workspace.resolve("build.gradle.kts")
        build.writeText(
            build.readText() + """
            workCards {
                activeDirectory.set("$active")
                archivedDirectory.set("$archived")
            }
        """,
        )
    }

    override fun runExample(workspace: TestWorkspace, command: String) = workCardsRunner(workspace, *command.removePrefix("./gradlew ").split(" ").toTypedArray()).build().output.trimEnd()

    override val expectedCommands = listOf(
        "explainWorkCard --card=ART-7 --section=Goal",
        "explainWorkCard --card=ART-7",
        "findWorkCardReferences --card=ART-7",
        "listWorkCards",
        "listWorkCards --card-status=archived",
        "listWorkCards --filter-field=size --filter-value=S",
        "checkWorkCards --json",
        "listWorkCards --card-status=archived --sort=entered --limit=2",
        "nextWorkCardId --prefix=ART",
        "showWorkCardExample",
    ).map { "./gradlew $it -q --console=plain" }

    private fun configure(workspace: TestWorkspace) {
        workspace.resolve("settings.gradle.kts").writeText("")
        workspace.resolve("build.gradle.kts").writeText("plugins { id(\"com.zegreatrob.tools.work-cards\") }")
    }

    override fun install(workspace: TestWorkspace, target: String?, force: Boolean): Installation {
        configure(workspace)
        val options = listOfNotNull(target?.let { "--target=$it" }, "--force".takeIf { force })
        val result = workCardsRunner(workspace, "installWorkCardsSkill", "-q", *options.toTypedArray()).run()
        return Installation(result.task(":installWorkCardsSkill")?.outcome == TaskOutcome.SUCCESS, result.output.trimEnd())
    }

    override fun exportSkill(workspace: TestWorkspace): String {
        configure(workspace)
        return workCardsRunner(workspace, "showWorkCardsSkill", "-q", "--console=plain").build().output
    }
}
