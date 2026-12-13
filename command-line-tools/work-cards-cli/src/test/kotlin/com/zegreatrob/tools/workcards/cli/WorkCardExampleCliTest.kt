package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec
import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec.ExampleResult
import java.io.File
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
}
