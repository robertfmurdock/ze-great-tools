package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import java.io.File
import kotlin.test.Test

class ListWorkCardFieldsCliTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: File
    private lateinit var fieldOptions: List<String>

    override fun configure(fields: List<Field>) {
        fieldOptions = fields.flatMap { listOf("--field", it.toJson()) }
    }

    override fun list(): String = runPackagedCli(workspace, "list", *fieldOptions.toTypedArray()).stdout.trimEnd()

    @Test
    fun fieldOptionsReplaceSettingsFileFields() = setup(object {
        val fileField = Field("owner", "No owner", frontmatterKey = "owner")
        val flagField = Field("estimate", "No estimate", frontmatterKey = "estimate")
    }) {
        workspace.writeSettingsFile("fields" to "[${fileField.toJson()}]")
        writeCard("agents.d/work/CPL-1-card.md", "---\nowner: team\nestimate: 2 hours\n---\n# One")
    } exercise {
        runPackagedCli(workspace, "list", "--field", flagField.toJson())
    } verify { run ->
        run.assertIsEqualTo(
            CliRun(0, "**Active work cards (1)**\n\n- One · 2 hours · [`agents.d/work/CPL-1-card.md`](agents.d/work/CPL-1-card.md)\n", ""),
        )
    }

    @Test
    fun fieldWithBothSourcesFailsNamingTheField() = setup(object {
        val field = Field("estimate", "none", section = "Time", pattern = "x", frontmatterKey = "estimate")
    }) {
        workspace.resolve("agents.d/work").mkdirs()
    } exercise {
        runPackagedCli(workspace, "list", "--field", field.toJson())
    } verify { run ->
        run.exitCode.assertIsEqualTo(1, run.toString())
        run.stderr
            .contains("Work card field 'estimate' needs either frontmatterKey, or both section and pattern.")
            .assertIsEqualTo(true, run.stderr)
    }

    @Test
    fun malformedSettingsFileFailsNamingTheFile() = setup(object {
    }) {
        workspace.resolve("agents.d/work").mkdirs()
        workspace.resolve(".work-cards").writeText("{ not json")
    } exercise {
        runPackagedCli(workspace, "list")
    } verify { run ->
        run.exitCode.assertIsEqualTo(1, run.toString())
        run.stderr.contains("Failed to parse .work-cards").assertIsEqualTo(true, run.stderr)
    }
}
