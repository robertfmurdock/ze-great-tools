package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.mkdirs
import com.zegreatrob.tools.workcards.writeText
import kotlin.test.Test

class ListWorkCardFieldsCliTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: TestWorkspace
    private lateinit var fieldOptions: List<String>

    override fun configure(fields: List<Field>) {
        fieldOptions = fields.flatMap { listOf("--field", it.toJson()) }
    }

    override fun list(): String = runPackagedCli(workspace, "list", *fieldOptions.toTypedArray()).stdout.trimEnd()

    override fun listFiltered(field: String, value: String): String = runPackagedCli(workspace, "list", *fieldOptions.toTypedArray(), "--filter-field", field, "--filter-value", value).stdout.trimEnd()

    override fun filterFailure(field: String, value: String): String = runPackagedCli(workspace, "list", *fieldOptions.toTypedArray(), "--filter-field", field, "--filter-value", value).let {
        if (it.exitCode == 0) "" else it.stderr
    }

    @Test
    fun filterMatchesActualFieldValueRatherThanMissingPlaceholder() = setup(object {
        val field = Field("owner", "none", frontmatterKey = "owner")
    }) {
        writeCard("agents.d/work/CPL-1-present.md", "---\nowner: none\n---\n# Present")
        writeCard("agents.d/work/CPL-2-missing.md", "# Missing")
    } exercise {
        runPackagedCli(workspace, "list", "--field", field.toJson(), "--filter-field", "owner", "--filter-value", "none")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "**Active work cards (1)**\n\n- Present · none · [`agents.d/work/CPL-1-present.md`](agents.d/work/CPL-1-present.md)\n", ""))
    }

    @Test
    fun filterSettingsCanBeOverriddenByFlags() = setup(object {
        val field = Field("owner", "none", frontmatterKey = "owner")
    }) {
        workspace.writeSettingsFile("fields" to "[${field.toJson()}]", "filterField" to "\"owner\"", "filterValue" to "\"other\"")
        writeCard("agents.d/work/CPL-1-card.md", "---\nowner: team\n---\n# One")
    } exercise {
        runPackagedCli(workspace, "list", "--filter-value", "team")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "**Active work cards (1)**\n\n- One · team · [`agents.d/work/CPL-1-card.md`](agents.d/work/CPL-1-card.md)\n", ""))
    }

    @Test
    fun filterAppliesToSelectedArchivedCards() = setup(object {
        val field = Field("owner", "none", frontmatterKey = "owner")
    }) {
        writeCard("agents.d/work/CPL-1-card.md", "---\nowner: team\n---\n# Active")
        writeCard("agents.d/work_completed/CPL-2-card.md", "---\nowner: team\n---\n# Archived")
    } exercise {
        runPackagedCli(workspace, "list", "--status", "archived", "--field", field.toJson(), "--filter-field", "owner", "--filter-value", "team")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "**Archived work cards (1)**\n\n- Archived · team · [`agents.d/work_completed/CPL-2-card.md`](agents.d/work_completed/CPL-2-card.md)\n", ""))
    }

    @Test
    fun incompleteFilterFails() = setup(object {}) {
        workspace.resolve("agents.d/work").mkdirs()
    } exercise {
        runPackagedCli(workspace, "list", "--filter-field", "owner")
    } verify { run ->
        run.exitCode.assertIsEqualTo(1)
        run.stderr.contains("Both filter field and filter value are required.").assertIsEqualTo(true, run.stderr)
    }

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
    fun invalidFieldJsonShowsAUsableExample() = setup(object {
        val field = """{"name":"size","missing":"?","frontMatterKey":"size"}"""
    }) exercise {
        runPackagedCli(workspace, "list", "--field", field)
    } verify { run ->
        run.exitCode.assertIsEqualTo(1)
        run.stdout.assertIsEqualTo("")
        run.stderr.contains("Unknown field setting 'frontMatterKey'").assertIsEqualTo(true, run.stderr)
        run.stderr.contains("""{"name":"size","missing":"?","frontmatterKey":"size"}""").assertIsEqualTo(true, run.stderr)
        run.stderr.contains("ignoreUnknownKeys").assertIsEqualTo(false, run.stderr)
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

    @Test
    fun malformedPatternReportsAnOptionError() = setup(object {
        val field = Field("owner", "none", section = "People", pattern = "[")
    }) exercise {
        runPackagedCli(workspace, "list", "--field", field.toJson())
    } verify { run ->
        run.exitCode.assertIsEqualTo(1)
        run.stdout.assertIsEqualTo("")
        run.stderr.contains("invalid value for --field:").assertIsEqualTo(true, run.stderr)
    }
}
