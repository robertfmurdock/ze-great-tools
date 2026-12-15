package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec
import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec.ExampleResult
import com.zegreatrob.tools.workcards.linkTo
import com.zegreatrob.tools.workcards.mkdirs
import com.zegreatrob.tools.workcards.writeText
import kotlin.test.Test

class WorkCardExampleCliTest : WorkCardExampleTestSpec {
    @Test
    fun markdownFlagOverridesRenderedSetting() = setup(object {
        val source = "**Example**"
    }) {
        workspace.writeSettingsFile("exampleFile" to "card.md".jsonString(), "format" to "rendered".jsonString())
        workspace.resolve("card.md").writeText(source)
    } exercise {
        runPackagedCli(workspace, "example", "--format", "markdown")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "$source\n", ""))
    }

    override lateinit var workspace: TestWorkspace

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
        project.resolve("example.md").linkTo(outside)
    } exercise {
        runPackagedCli(project, "example", "--example-file", path)
    } verify { run ->
        run.assertIsEqualTo(CliRun(1, "", "Work card example must be relative to and inside the workspace.\n"))
    }
}
