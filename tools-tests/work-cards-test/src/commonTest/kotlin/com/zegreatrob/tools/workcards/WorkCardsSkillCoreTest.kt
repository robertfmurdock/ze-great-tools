package com.zegreatrob.tools.workcards

class WorkCardsSkillCoreTest : WorkCardsSkillTestSpec {
    override val expectedCommands = listOf("section", "read", "incoming", "active", "archive", "matching", "suggest", "sample")

    override fun exportSkill(workspace: TestWorkspace) = workCardsSkill(
        explain = "read",
        section = "section",
        references = "incoming",
        list = "active",
        archived = "archive",
        filter = "matching",
        next = "suggest",
        example = "sample",
    )
}
