package com.zegreatrob.tools.workcards

class WorkCardsSkillFunctionalTest : WorkCardsSkillTestSpec {
    override val expectedCommands = listOf(
        "explainWorkCard --card=ART-7 --section=Goal",
        "explainWorkCard --card=ART-7",
        "findWorkCardReferences --card=ART-7",
        "listWorkCards",
        "listWorkCards --card-status=archived",
        "listWorkCards --filter-field=size --filter-value=S",
        "nextWorkCardId --prefix=ART",
        "showWorkCardExample",
    ).map { "./gradlew $it -q --console=plain" }

    override fun exportSkill(workspace: TestWorkspace): String {
        workspace.resolve("settings.gradle.kts").writeText("")
        workspace.resolve("build.gradle.kts").writeText("plugins { id(\"com.zegreatrob.tools.work-cards\") }")
        return workCardsRunner(workspace, "showWorkCardsSkill", "-q", "--console=plain").build().output
    }
}
