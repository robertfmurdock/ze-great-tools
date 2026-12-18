@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.InstallWorkCardsSkillTestSpec.Installation

class WorkCardsSkillCoreTest : InstallWorkCardsSkillTestSpec {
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

    override fun install(workspace: TestWorkspace, target: String?, force: Boolean) = try {
        Installation(true, installWorkCardsSkill(WorkspaceFile(workspace.path), exportSkill(workspace), target ?: "agents", force))
    } catch (failure: IllegalArgumentException) {
        Installation(false, failure.message.orEmpty())
    }
}
