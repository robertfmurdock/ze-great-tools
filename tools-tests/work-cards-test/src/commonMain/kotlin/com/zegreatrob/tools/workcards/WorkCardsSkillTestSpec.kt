package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

interface WorkCardsSkillTestSpec {
    val expectedCommands: List<String>
    fun exportSkill(workspace: TestWorkspace): String

    @Test
    fun exportsInstallableSkillBeforeCardsAreConfigured() = setup(object {
        val workspace = TestWorkspace()
    }) exercise {
        exportSkill(workspace)
    } verifyAnd { markdown ->
        val lines = markdown.lines()
        lines.take(2).assertIsEqualTo(listOf("---", "name: work-cards"))
        lines[2].startsWith("description: ").assertIsEqualTo(true)
        lines[2].substringAfter(": ").contains("work card").assertIsEqualTo(true)
        lines[3].assertIsEqualTo("---")
        lines.filter { it.startsWith("    ") }.map { it.trim() }
            .assertIsEqualTo(expectedCommands)
    } teardown {
        workspace.deleteRecursively()
    }
}
