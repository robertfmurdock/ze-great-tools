package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.ExplainOutcome
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.mkdirs
import com.zegreatrob.tools.workcards.writeText
import kotlin.test.Test

class ExplainWorkCardCliTest : ExplainWorkCardTestSpec {
    override lateinit var workspace: TestWorkspace
    private lateinit var options: List<String>

    @Test
    fun rendersOnlySelectedSectionWithOriginalReferenceLocation() = setup(object {
        val path = "agents.d/work/ART-7-card.md"
    }) {
        workspace.resolve("agents.d/work").mkdirs()
        workspace.resolve(path).writeText("# Skip\n## Goal\n\n**Read** [notes](notes.md)\n## Later")
    } exercise {
        runPackagedCli(workspace, "explain", "ART-7", "--section", "Goal", "--format", "rendered")
    } verify { run ->
        run.exitCode.assertIsEqualTo(0, run.stderr)
        run.stdout.contains("ART-7 (active) — $path").assertIsEqualTo(true)
        run.stdout.contains("Goal").assertIsEqualTo(true)
        run.stdout.contains("Read notes").assertIsEqualTo(true)
        run.stdout.contains("4 → agents.d/work/notes.md").assertIsEqualTo(true)
        run.stdout.contains(Regex("Skip|Later|##|[0-9] \\|")).assertIsEqualTo(false)
    }

    override fun configure(settings: WorkCardSettings) {
        options = listOfNotNull(
            settings.section?.let { listOf("--section", it) },
            settings.activeDirectory?.let { listOf("--active-directory", it) },
            settings.archivedDirectory?.let { listOf("--archived-directory", it) },
        ).flatten()
    }

    override fun explain(cardId: String): ExplainOutcome {
        val run = runPackagedCli(workspace, "explain", cardId, *options.toTypedArray())
        return if (run.exitCode == 0) {
            ExplainOutcome.Report(run.stdout.removeSuffix("\n"))
        } else {
            ExplainOutcome.Failure(run.stderr)
        }
    }
}
