package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.mkdirs
import com.zegreatrob.tools.workcards.writeText
import kotlin.test.Test

class WorkCardsCliTest {
    @Test
    fun helpShowsHowToReadOneSectionInAnotherWorkspace() = setup(object {
        val command = cli()
    }) exercise {
        command.test("--help")
    } verify { result ->
        val help = result.stdout.replace(Regex("\\s+"), " ")
        help.contains("work-cards explain ART-7 --section Goal --workspace").assertIsEqualTo(true, help)
    }

    @Test
    fun reportsVersion() = setup(object {
        val workspace = TestWorkspace()
    }) exercise {
        runPackagedCli(workspace, "--version")
    } verifyAnd { run ->
        run.exitCode.assertIsEqualTo(0, run.stderr)
        run.stdout.trim().assertIsEqualTo("work-cards version $WORK_CARDS_VERSION")
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun referencesHelpLocatesSettingsAndDefaultDirectories() = setup(object {
        val workspace = TestWorkspace()
    }) exercise {
        runPackagedCli(workspace, "references", "--help")
    } verifyAnd { run ->
        run.exitCode.assertIsEqualTo(0, run.stderr)
        val help = run.stdout.replace(Regex("\\s+"), " ")
        help.contains("Workspace root and location of .work-cards").assertIsEqualTo(true, help)
        help.contains("(default: agents.d/work)").assertIsEqualTo(true, help)
        help.contains("(default: agents.d/work_completed)").assertIsEqualTo(true, help)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun workspaceOptionLooksOutsideWorkingDirectory() = setup(object {
        val elsewhere = TestWorkspace()
        val workspace = TestWorkspace().apply {
            resolve("agents.d/work").mkdirs()
            resolve("agents.d/work/TOOL-1-card.md").writeText("# TOOL-1")
        }
    }) exercise {
        runPackagedCli(elsewhere, "explain", "TOOL-1", "--workspace", workspace.path)
    } verifyAnd { run ->
        run.assertIsEqualTo(CliRun(0, "TOOL-1 (active) — agents.d/work/TOOL-1-card.md\n1 | # TOOL-1\n", ""))
    } teardown {
        elsewhere.deleteRecursively()
        workspace.deleteRecursively()
    }

    @Test
    fun missingCardFailsOnStderrWithNonzeroExit() = setup(object {
        val workspace = TestWorkspace()
    }) exercise {
        runPackagedCli(workspace, "explain", "TOOL-1")
    } verifyAnd { run ->
        run.assertIsEqualTo(
            CliRun(1, "", "No work card TOOL-1 in agents.d/work or agents.d/work_completed.\n"),
        )
    } teardown {
        workspace.deleteRecursively()
    }
}
