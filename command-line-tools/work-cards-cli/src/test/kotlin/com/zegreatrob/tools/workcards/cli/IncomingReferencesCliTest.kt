package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.IncomingReferencesTestSpec
import java.io.File
import java.nio.file.Files
import kotlin.test.Test

class IncomingReferencesCliTest : IncomingReferencesTestSpec {
    override lateinit var workspace: File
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
        Files.createSymbolicLink(workspace.resolve("alias.md").toPath(), workspace.resolve("docs/résumé.md").toPath())
        Files.createSymbolicLink(workspace.resolve("mirror").toPath(), workspace.resolve("docs").toPath())
    } exercise {
        runPackagedCli(workspace, "references", "TOOL-1")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "Incoming references to TOOL-1\ndocs/résumé.md:2 → $target\n", ""))
    }
}
