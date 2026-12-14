package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.NextWorkCardTestSpec
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.mkdirs
import com.zegreatrob.tools.workcards.writeText
import kotlin.test.Test

class NextWorkCardCliTest : NextWorkCardTestSpec {
    override lateinit var workspace: TestWorkspace
    override fun configure() = Unit
    override fun suggest(prefix: String): Result<String> {
        val result = runPackagedCli(
            workspace, "next", "--workspace", workspace.path,
            "--active-directory", "cards", "--archived-directory", "done", "--prefix", prefix,
        )
        return if (result.exitCode == 0) Result.success(result.stdout.trim()) else Result.failure(IllegalStateException(result.stderr))
    }

    @Test fun settingsSupplyPrefixAndDirectories() = setup(object {}) {
        workspace.writeSettingsFile(
            "prefix" to "tool".jsonString(),
            "activeDirectory" to "cards".jsonString(),
            "archivedDirectory" to "done".jsonString(),
        )
        workspace.resolve("cards").mkdirs()
        workspace.resolve("done").mkdirs()
        workspace.resolve("done/TOOL-3-old.md").writeText("")
    } exercise {
        runPackagedCli(workspace, "next", "--workspace", workspace.path)
    } verify { it.assertIsEqualTo(CliRun(0, "tool-4\n", "")) }
}
