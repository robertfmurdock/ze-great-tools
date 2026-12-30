package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Listing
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

    override fun sortedListing(status: String, sort: String, direction: String?): Listing = runPackagedCli(
        workspace,
        "list",
        *fieldOptions.toTypedArray(),
        "--status",
        status,
        "--sort",
        sort,
        *listOfNotNull(direction?.let { "--direction=$it" }).toTypedArray(),
    ).listing()

    override fun orderedListing(status: String, completion: String, direction: String?): Listing = runPackagedCli(
        workspace,
        "list",
        *fieldOptions.toTypedArray(),
        "--status",
        status,
        "--completion",
        completion,
        *listOfNotNull(direction?.let { "--direction=$it" }).toTypedArray(),
    ).listing()

    override fun list(): String = runPackagedCli(workspace, "list", *fieldOptions.toTypedArray()).successfulReport()

    override fun listFiltered(field: String, value: String, operator: String?): String = filtered(field, value, operator).successfulReport()

    override fun filterFailure(field: String, value: String, operator: String?): String = filtered(field, value, operator).let {
        if (it.exitCode == 0) "" else it.stderr
    }

    private fun filtered(field: String, value: String, operator: String?) = runPackagedCli(
        workspace,
        "list",
        *fieldOptions.toTypedArray(),
        "--filter-field=$field",
        "--filter-value=$value",
        *listOfNotNull(operator?.let { "--filter-operator=$it" }).toTypedArray(),
    )

    @Test
    fun retiredCompletionSettingStopsTheListEvenWithAnExplicitSort() = setup(object {}) {
        workspace.writeSettingsFile("completion" to "\"git\"")
        writeCard("agents.d/work/CPL-1-a.md", "# Active")
    } exercise {
        ListWorkCards(acceptCompletionSetting = false).test(listOf("--workspace=${workspace.path}", "--sort=id"))
    } verify { run ->
        run.statusCode.assertIsEqualTo(1, run.stderr)
        run.stdout.assertIsEqualTo("")
        run.stderr.contains("Replace completion in .work-cards with sort").assertIsEqualTo(true, run.stderr)
        run.stderr.contains("entered").assertIsEqualTo(true, run.stderr)
    }

    @Test
    fun explicitSortOverridesInheritedCompletion() = setup(object {}) {
        workspace.writeSettingsFile("completion" to "\"git\"", "direction" to "\"newest\"")
        writeCard("agents.d/work/CPL-1-a.md", "# Active")
    } exercise {
        runPackagedCli(workspace, "list", "--sort=id")
    } verify { run ->
        run.successfulReport().lines().last().substringBefore(" · [").assertIsEqualTo("- Active")
    }

    @Test
    fun explicitDirectionRequiresADateSort() = setup(object {}) {
        workspace.resolve("agents.d/work").mkdirs()
    } exercise {
        runPackagedCli(workspace, "list", "--sort=id", "--direction=oldest")
    } verify { run ->
        run.exitCode.assertIsEqualTo(1)
        run.stderr.contains("Set --sort=created, entered or field:NAME before using --direction").assertIsEqualTo(true, run.stderr)
    }

    @Test
    fun explicitDateSortReplacesBothConfiguredSelectorsButKeepsDirection() = setup(object {
        val date = Field("done", "?", frontmatterKey = "done")
    }) {
        workspace.writeSettingsFile("sort" to "\"id\"", "completion" to "\"git\"", "direction" to "\"oldest\"")
        writeCard("agents.d/work/CPL-1-a.md", "---\ndone: 2026-02-01\n---\n# Later")
        writeCard("agents.d/work/CPL-2-b.md", "---\ndone: 2026-01-01\n---\n# Earlier")
    } exercise {
        runPackagedCli(workspace, "list", "--field", date.toJson(), "--sort=field:done")
    } verify { run ->
        run.successfulReport().lines().drop(2).map { it.substringBefore(" · [") }
            .assertIsEqualTo(listOf("- Earlier · 2026-01-01", "- Later · 2026-02-01"))
    }

    @Test
    fun conflictingSettingsFailWhenNoSelectorOverridesThem() = setup(object {}) {
        workspace.writeSettingsFile("sort" to "\"id\"", "completion" to "\"git\"")
        workspace.resolve("agents.d/work").mkdirs()
    } exercise {
        runPackagedCli(workspace, "list")
    } verify { run ->
        run.exitCode.assertIsEqualTo(1)
        run.stderr.contains("Choose either --sort or deprecated --completion").assertIsEqualTo(true, run.stderr)
    }

    @Test
    fun conflictingFlagsNameBothSelectors() = setup(object {}) {
        workspace.resolve("agents.d/work").mkdirs()
    } exercise {
        runPackagedCli(workspace, "list", "--sort=id", "--completion=git")
    } verify { run ->
        run.exitCode.assertIsEqualTo(1)
        run.stderr.contains("Choose either --sort or deprecated --completion").assertIsEqualTo(true, run.stderr)
    }

    @Test
    fun completionFlagsOverrideSettingsAndSortOnlyMatchingCards() = setup(object {
        val date = Field("date", "?", section = "Done", pattern = "On (.*)")
        val owner = Field("owner", "?", frontmatterKey = "owner")
    }) {
        workspace.writeSettingsFile(
            "fields" to "[${date.toJson()},${owner.toJson()}]",
            "sort" to "\"created\"",
            "direction" to "\"newest\"",
        )
        writeCard("agents.d/work_completed/CPL-1-a.md", "---\nowner: a\n---\n# Later\n## Done\nOn 2026-02-01")
        writeCard("agents.d/work_completed/CPL-2-b.md", "---\nowner: a\n---\n# Earlier\n## Done\nOn 2026-01-01")
        writeCard("agents.d/work_completed/CPL-3-c.md", "# Other")
    } exercise {
        runPackagedCli(
            workspace, "list", "--status", "archived", "--completion", "field:date", "--direction", "oldest",
            "--filter-field", "owner", "--filter-value", "a",
        )
    } verify { run ->
        run.exitCode.assertIsEqualTo(0, run.stderr)
        run.stdout.trimEnd().lines().drop(2).map { it.substringBefore(" · [") }
            .assertIsEqualTo(listOf("- Earlier · 2026-01-01 · a", "- Later · 2026-02-01 · a"))
    }

    @Test
    fun activeOnlyHasNoCompletionEvenWithADate() = setup(object {
        val date = Field("done", "?", frontmatterKey = "done")
    }) {
        writeCard("agents.d/work/CPL-1-a.md", "---\ndone: 2026-01-01\n---\n# Active")
    } exercise {
        runPackagedCli(workspace, "list", "--field", date.toJson(), "--completion", "field:done")
    } verify { run ->
        run.successfulReport().lines().last().substringBefore(" · [").assertIsEqualTo("- Active · 2026-01-01 · completion unknown")
    }

    @Test
    fun unknownCompletionFieldNamesTheMissingConfiguration() = setup(object {}) {
        workspace.resolve("agents.d/work").mkdirs()
    } exercise {
        runPackagedCli(workspace, "list", "--completion", "field:done")
    } verify { run ->
        run.exitCode.assertIsEqualTo(1)
        run.stderr.contains("Unknown completion field 'done'").assertIsEqualTo(true, run.stderr)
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
    fun operatorFlagOverridesSettingsWithinArchivedSelection() = setup(object {
        val field = Field("size", "?", frontmatterKey = "size")
    }) {
        workspace.writeSettingsFile("fields" to "[${field.toJson()}]", "filterField" to "\"size\"", "filterValue" to "\"5\"", "filterOperator" to "\"lt\"")
        writeCard("agents.d/work/CPL-1-active.md", "---\nsize: 9\n---\n# Active")
        writeCard("agents.d/work_completed/CPL-2-old.md", "---\nsize: 8\n---\n# Archived")
        writeCard("agents.d/work_completed/CPL-3-small.md", "---\nsize: 2\n---\n# Small")
    } exercise {
        runPackagedCli(workspace, "list", "--status", "archived", "--filter-operator", "gt")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "**Archived work cards (1)**\n\n- Archived · 8 · [`agents.d/work_completed/CPL-2-old.md`](agents.d/work_completed/CPL-2-old.md)\n", ""))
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
