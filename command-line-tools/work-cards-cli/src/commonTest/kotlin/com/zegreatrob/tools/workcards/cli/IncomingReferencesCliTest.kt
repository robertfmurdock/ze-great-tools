package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.IncomingReferencesTestSpec
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.linkTo
import kotlin.test.Test

class IncomingReferencesCliTest : IncomingReferencesTestSpec {
    override lateinit var workspace: TestWorkspace
    private lateinit var active: String
    private lateinit var archived: String
    override fun configure(active: String, archived: String) {
        this.active = active
        this.archived = archived
    }
    override fun references(id: String): IncomingReferencesTestSpec.Outcome {
        val run = runPackagedCli(workspace, "references", id, "--active-directory", active, "--archived-directory", archived)
        return if (run.exitCode == 0) {
            IncomingReferencesTestSpec.Outcome.Report(run.stdout.trimEnd())
        } else {
            IncomingReferencesTestSpec.Outcome.Failure(run.stderr)
        }
    }

    @Test
    fun searchesRealMarkdownButSkipsLinkedFilesAndDirectories() = setup(object {
        val target = "agents.d/work/TOOL-1-card.md"
        val note = "[card](/$target)"
    }) {
        writeFile(target, "# TOOL-1")
        writeFile("docs/résumé.md", "Intro\r\n$note\r\n")
        workspace.resolve("alias.md").linkTo(workspace.resolve("docs/résumé.md"))
        workspace.resolve("mirror").linkTo(workspace.resolve("docs"))
    } exercise {
        runPackagedCli(workspace, "references", "TOOL-1")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "Incoming references to TOOL-1\ndocs/résumé.md:2 → $target\n", ""))
    }
}
