package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Outcome
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Settings
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.mkdirs
import com.zegreatrob.tools.workcards.writeText
import kotlin.test.Test

interface ListWorkCardsCliTestSpec : ListWorkCardsTestSpec {
    @Test
    fun unknownStatusFails() = setup(object {}) {
        configure(Settings())
        writeFile("agents.d/work/TOOL-1-active.md", "# Active")
        writeFile("agents.d/work_completed/TOOL-2-old.md", "# Archived")
    } exercise {
        list("pending")
    } verify { outcome ->
        outcome.assertFailureContains("invalid choice: pending")
    }
}

class ListWorkCardsCliTest : ListWorkCardsCliTestSpec {
    @Test
    fun rendersListFromWorkspaceSettingsEvenWhenPiped() = setup(object {
        val path = "agents.d/work/ART-7-card.md"
    }) {
        workspace.writeSettingsFile("format" to "rendered".jsonString())
        workspace.resolve("agents.d/work").mkdirs()
        workspace.resolve(path).writeText("# Read me")
    } exercise {
        runPackagedCli(workspace, "list")
    } verify { run ->
        run.exitCode.assertIsEqualTo(0, run.stderr)
        run.stdout.lines().first().trim().assertIsEqualTo("Active work cards (1)")
        run.stdout.contains("Read me · $path").assertIsEqualTo(true, run.stdout)
        run.stdout.indexOf(path).assertIsEqualTo(run.stdout.lastIndexOf(path), run.stdout)
    }

    override lateinit var workspace: TestWorkspace
    private lateinit var settings: Settings
    override fun configure(settings: Settings) {
        this.settings = settings
    }

    override fun list(status: String?): Outcome {
        val arguments = listOf("list", "--workspace", workspace.path) +
            listOfNotNull(settings.activeDirectory?.let { listOf("--active-directory", it) }).flatten() +
            listOfNotNull(settings.archivedDirectory?.let { listOf("--archived-directory", it) }).flatten() +
            listOfNotNull(status?.let { "--status" }, status)
        val result = runPackagedCli(workspace, *arguments.toTypedArray())
        return if (result.exitCode == 0) Outcome.Report(result.stdout.trimEnd()) else Outcome.Failure(result.stderr)
    }

    @Test
    fun workspaceOptionLocatesCardsAndSettingsFileFromAnotherDirectory() = setup(object {
        val elsewhere = TestWorkspace()
        val cards = TestWorkspace().apply {
            writeSettingsFile("activeDirectory" to "docs/cards".jsonString())
            resolve("docs/cards").mkdirs()
            resolve("docs/cards/TOOL-1-card.md").writeText("# TOOL-1")
        }
    }) exercise {
        runPackagedCli(elsewhere, "list", "--workspace", cards.path)
    } verifyAnd { run ->
        run.assertIsEqualTo(CliRun(0, "**Active work cards (1)**\n\n- TOOL-1 · [`docs/cards/TOOL-1-card.md`](docs/cards/TOOL-1-card.md)\n", ""))
    } teardown {
        elsewhere.deleteRecursively()
        cards.deleteRecursively()
    }

    @Test
    fun oversizedCardNumberReportsTheFullInput() = setup(object {
        val number = "99999999999999999999999"
    }) {
        workspace.resolve("agents.d/work").mkdirs()
        workspace.resolve("agents.d/work/TOOL-$number-big.md").writeText("# Big")
    } exercise {
        runPackagedCli(workspace, "list")
    } verify { run ->
        run.assertIsEqualTo(CliRun(1, "", "For input string: \"$number\"\n"))
    }
}
