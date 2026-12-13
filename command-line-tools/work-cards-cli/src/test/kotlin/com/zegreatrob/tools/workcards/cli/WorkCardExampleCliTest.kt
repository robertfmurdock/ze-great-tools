package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec
import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec.ExampleResult
import java.io.File
import java.nio.file.Files
import kotlin.test.Test

class WorkCardExampleCliTest : WorkCardExampleTestSpec {
    override lateinit var workspace: File

    override fun configure(exampleFile: String?) {
        workspace.writeSettingsFile("exampleFile" to exampleFile?.jsonString())
    }

    override fun example(): ExampleResult {
        val run = runPackagedCli(workspace.parentFile, "example", "--workspace", workspace.name)
        run.exitCode.assertIsEqualTo(if (run.stderr.isEmpty()) 0 else 1, run.stderr)
        return ExampleResult(run.stdout.removeSuffix("\n"), run.stderr)
    }

    @Test
    fun flagOverridesSettingsInSelectedWorkspace() = setup(object {
        val target = workspace.resolve("project").apply { mkdirs() }
    }) {
        target.writeSettingsFile("exampleFile" to "default.md".jsonString())
        target.resolve("override.md").writeText("# Override")
    } exercise {
        runPackagedCli(workspace, "example", "--workspace", "project", "--example-file", "override.md")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "# Override\n", ""))
    }

    @Test
    fun rejectsExampleSymlinkLeavingSelectedWorkspace() = rejectsOutsideExample("example.md")

    @Test
    fun rejectsOutsideExampleAfterResolvingMissingParent() = rejectsOutsideExample("missing/../example.md")

    private fun rejectsOutsideExample(path: String) = setup(object {
        val project = workspace.resolve("project").apply { mkdirs() }
        val outside = workspace.resolve("outside.md").apply { writeText("Outside") }
    }) {
        Files.createSymbolicLink(project.resolve("example.md").toPath(), outside.toPath())
    } exercise {
        runPackagedCli(project, "example", "--example-file", path)
    } verify { run ->
        run.assertIsEqualTo(CliRun(1, "", "Work card example must be relative to and inside the workspace.\n"))
    }
}
