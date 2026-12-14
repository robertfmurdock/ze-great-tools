package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.WorkCardsSkillTestSpec

class WorkCardsSkillCliTest : WorkCardsSkillTestSpec {
    override val expectedCommands = listOf(
        "work-cards explain ART-7 --section Goal",
        "work-cards explain ART-7",
        "work-cards references ART-7",
        "work-cards list",
        "work-cards list --status archived",
        "work-cards list --filter-field size --filter-value S",
        "work-cards next --prefix ART",
        "work-cards example",
    )

    override fun exportSkill(workspace: TestWorkspace): String {
        val run = runPackagedCli(workspace, "skill")
        run.exitCode.assertIsEqualTo(0, run.stderr)
        run.stderr.assertIsEqualTo("")
        return run.stdout
    }
}
