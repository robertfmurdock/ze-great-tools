package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.tools.workcards.InstallWorkCardsSkillTestSpec
import com.zegreatrob.tools.workcards.InstallWorkCardsSkillTestSpec.Installation
import com.zegreatrob.tools.workcards.TestWorkspace

class WorkCardsSkillCliTest : InstallWorkCardsSkillTestSpec {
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

    override fun install(workspace: TestWorkspace, target: String?, force: Boolean): Installation {
        val options = listOfNotNull(target?.let { "--install=$it" } ?: "--install", "--force".takeIf { force })
        val run = runPackagedCli(workspace, "skill", *options.toTypedArray())
        if (run.exitCode == 0) {
            run.stderr.assertIsEqualTo("")
            return Installation(true, run.stdout.trimEnd())
        }
        run.exitCode.assertIsEqualTo(1)
        run.stdout.assertIsEqualTo("")
        return Installation(false, run.stderr.trimEnd())
    }
}
