package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.runProcess
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface ListWorkCardFieldsTestSpec {
    var workspace: TestWorkspace
    fun configure(fields: List<Field>)
    fun list(): String
    data class Listing(val report: String, val warnings: List<String>)

    fun sortedListing(status: String, sort: String, direction: String? = null): Listing
    fun orderedListing(status: String, completion: String, direction: String? = null): Listing
    fun sorted(status: String, sort: String, direction: String? = null) = sortedListing(status, sort, direction).report
    fun ordered(status: String, completion: String, direction: String? = null) = orderedListing(status, completion, direction).report

    fun listFiltered(field: String, value: String, operator: String? = null): String
    fun filterFailure(field: String, value: String, operator: String? = null): String

    data class Field(
        val name: String,
        val missing: String?,
        val section: String? = null,
        val pattern: String? = null,
        val frontmatterKey: String? = null,
    )

    @BeforeTest fun createWorkspace() {
        workspace = TestWorkspace()
    }

    @AfterTest fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    fun writeCard(path: String, content: String) {
        workspace.resolve(path).writeText(content)
    }

    @Test
    fun shallowHistoryWarnsOncePerGitListingUntilFullHistoryReturns() = setup(object {}) {
        configure(emptyList())
        git("init")
        writeCard("agents.d/work_completed/CPL-1-old.md", "# Older")
        commit(1)
        writeCard("agents.d/work_completed/CPL-2-new.md", "# Newer")
        commit(2)
        writeCard(".git/shallow", git("rev-parse", "HEAD"))
    } exercise {
        val shallow = listOf(orderedListing("archived", "git"), sortedListing("archived", "created"), sortedListing("archived", "entered"))
        workspace.resolve(".git/shallow").deleteRecursively()
        shallow to sortedListing("archived", "entered")
    } verify { (shallow, restored) ->
        shallow.map { it.report.rows() }.assertIsEqualTo(
            listOf("completion", "created", "entered").map { listOf("- Older · $it unknown", "- Newer · $it unknown") },
        )
        shallow.map { it.shallowWarnings() }.assertIsEqualTo(
            listOf("Archive completion", "Card creation", "Archive entry").map {
                listOf("This checkout is shallow. $it dates are unknown. Fetch full history and rerun, or sort by a recorded date field if your project has one.")
            },
        )
        restored.report.rows().assertIsEqualTo(listOf("- Newer", "- Older"))
        restored.shallowWarnings().assertIsEqualTo(emptyList())
    }

    private fun Listing.shallowWarnings() = warnings.filter { it.startsWith("This checkout is shallow.") }

    @Test
    fun completionWarnsThatItIsDeprecatedAndNamesItsSortReplacement() = setup(object {
        val date = Field("done", "?", frontmatterKey = "done")
    }) {
        configure(listOf(date))
        writeCard("agents.d/work_completed/CPL-1-a.md", "# Archived")
    } exercise {
        listOf(orderedListing("archived", "git"), orderedListing("archived", "field:done"), sortedListing("archived", "field:done"))
    } verify { listings ->
        listings.map { it.warnings }.assertIsEqualTo(
            listOf(
                listOf(
                    "--completion=git is deprecated. The next major release may remove it. " +
                        "To migrate now, use --sort=entered, which also dates active cards and can date renamed cards differently.",
                ),
                listOf(
                    "--completion=field:done is deprecated. The next major release may remove it. " +
                        "To migrate now, use --sort=field:done, which also dates active cards.",
                ),
                emptyList(),
            ),
        )
    }

    @Test
    fun oldestArchiveEntryUsesLatestMoveAndIgnoresLaterEdits() = setup(object {
        val first = "agents.d/work_completed/CPL-1-first card.md"
        val second = "agents.d/work_completed/CPL-2-second.md"
        val active = "agents.d/work/CPL-1-first card.md"
        val removed = "agents.d/work_completed/CPL-3-removed.md"
    }) {
        configure(emptyList())
        git("init")
        writeCard(first, "# First")
        writeCard(removed, "# Removed")
        commit(1)
        workspace.resolve("agents.d/work").mkdirs()
        git("mv", first, active)
        git("rm", removed)
        writeCard(second, "# Second")
        commit(2)
        git("mv", active, first)
        commit(3)
        writeCard(second, "# Edited")
        commit(4)
        writeCard(removed, "# Uncommitted")
    } exercise {
        ordered("archived", "git", "oldest")
    } verify { report ->
        report.lines().drop(2).map { it.substringBefore(" · [") }
            .assertIsEqualTo(listOf("- Edited", "- First", "- Uncommitted · completion unknown"))
    }

    private class January {
        val a = "agents.d/work/CPL-1-a.md"
        val b = "agents.d/work/CPL-2-b.md"
        val archive = "agents.d/work_completed"
        val renamed = "$archive/CPL-2-renamed.md"
    }

    private fun reopen(cards: January) = with(cards) {
        configure(emptyList())
        git("init")
        writeCard(a, "# A")
        commit(1)
        writeCard(b, "# B")
        commit(3)
        workspace.resolve(archive).mkdirs()
        git("mv", a, archive)
        commit(5)
        git("mv", "$archive/CPL-1-a.md", a)
        commit(8)
    }

    @Test
    fun reopenedCardKeepsCreationButStartsANewStay() = setup(January()) {
        reopen(this)
    } exercise {
        sorted("active", "created") to sorted("active", "entered")
    } verify { (created, entered) ->
        created.rows().assertIsEqualTo(listOf("- B", "- A"))
        entered.rows().assertIsEqualTo(listOf("- A", "- B"))
    }

    @Test
    fun creationAndEntrySurviveArchiveRename() = setup(January()) {
        reopen(this)
        git("mv", b, archive)
        commit(10)
        git("mv", a, archive)
        commit(12)
        git("mv", "$archive/CPL-2-b.md", renamed)
        commit(13)
        writeCard(renamed, "# Edited B")
        commit(14)
    } exercise {
        listOf("created", "entered").map { sorted("archived", it) } + ordered("archived", "git")
    } verify { reports ->
        reports.map { it.rows() }.assertIsEqualTo(
            listOf(listOf("- Edited B", "- A"), listOf("- A", "- Edited B"), listOf("- Edited B", "- A")),
        )
    }

    @Test
    fun mergeIntroducesArchivedCardOnFirstParent() = setup(object {
        val archive = "agents.d/work_completed"
    }) {
        configure(emptyList())
        git("init")
        writeCard("agents.d/work/CPL-1-a.md", "# First")
        commit(1)
        git("checkout", "-b", "side")
        writeCard("$archive/CPL-2-b.md", "# Merged")
        commit(2)
        git("checkout", "-")
        writeCard("agents.d/work/CPL-3-c.md", "# Middle")
        commit(3)
        git("-c", "user.name=Fixture", "-c", "user.email=test@example.org", "merge", "--no-commit", "side")
        commit(4)
        writeCard("$archive/CPL-1-copy.md", "# Duplicate")
    } exercise {
        sorted("all", "created") to sorted("all", "entered", "oldest")
    } verify { (created, entered) ->
        created.rows().assertIsEqualTo(
            listOf("- Merged (archived)", "- Middle (active)", "- First (active) · created unknown", "- Duplicate (archived) · created unknown"),
        )
        entered.rows().assertIsEqualTo(
            listOf("- Middle (active)", "- Merged (archived)", "- First (active) · entered unknown", "- Duplicate (archived) · entered unknown"),
        )
    }

    @Test
    fun returnAfterGapUsesCommitOrderEvenWhenClockMovesBack() = setup(object {
        val archived = "agents.d/work_completed/CPL-1-return.md"
    }) {
        configure(emptyList())
        git("init")
        writeCard(archived, "# Return")
        commit(9)
        git("rm", archived)
        writeCard("agents.d/work_completed/CPL-2-stay.md", "# Stay")
        commit(6)
        writeCard(archived, "# Return")
        commit(3)
    } exercise {
        sorted("archived", "created") to sorted("archived", "entered")
    } verify { (created, entered) ->
        created.rows().assertIsEqualTo(listOf("- Return", "- Stay"))
        entered.rows().assertIsEqualTo(listOf("- Stay", "- Return"))
    }

    private fun String.rows() = lines().drop(2).map { it.substringBefore(" · [") }

    private fun git(vararg args: String) = runProcess(listOf("git") + args, workspace.path)

    private fun commit(day: Int) {
        git("add", "agents.d")
        runProcess(
            listOf("git", "-c", "commit.gpgsign=false", "-c", "user.name=Fixture", "-c", "user.email=test@example.org", "commit", "-m", "Day $day"),
            workspace.path,
            mapOf("GIT_COMMITTER_DATE" to "2026-01-${day.toString().padStart(2, '0')}T12:00:00Z"),
        )
    }

    @Test
    fun newestDatesFirstWithUnknownCompletionsLast() = setup(object {
        val date = Field("done", "2099-01-01", frontmatterKey = "done")
    }) {
        configure(listOf(date))
        writeCard("agents.d/work/CPL-1-a.md", "---\ndone: 2030-01-01\n---\n# Active")
        writeCard("agents.d/work_completed/CPL-2-b.md", "# Missing")
        writeCard("agents.d/work_completed/CPL-3-c.md", "---\ndone: 2025-02-29\n---\n# Invalid")
        writeCard("agents.d/work_completed/CPL-4-d.md", "---\ndone: 2024-02-29\n---\n# Four")
        writeCard("agents.d/work_completed/CPL-10-e.md", "---\ndone: 2024-02-29T00:00:00Z\n---\n# Ten")
        writeCard("agents.d/work_completed/CPL-12-f.md", "---\ndone: 2024-02-29T00:00:01Z\n---\n# Latest")
    } exercise {
        sorted("all", "field:done", "oldest") to ordered("all", "field:done")
    } verify { (sorted, report) ->
        sorted.rows().assertIsEqualTo(
            listOf(
                "- Four (archived) · 2024-02-29",
                "- Ten (archived) · 2024-02-29T00:00:00Z",
                "- Latest (archived) · 2024-02-29T00:00:01Z",
                "- Active (active) · 2030-01-01",
                "- Missing (archived) · 2099-01-01 · field:done unknown",
                "- Invalid (archived) · 2025-02-29 · field:done unknown",
            ),
        )
        report.lines().drop(2).map { it.substringBefore(" · [") }.assertIsEqualTo(
            listOf(
                "- Latest (archived) · 2024-02-29T00:00:01Z",
                "- Four (archived) · 2024-02-29",
                "- Ten (archived) · 2024-02-29T00:00:00Z",
                "- Active (active) · 2030-01-01 · completion unknown",
                "- Missing (archived) · 2099-01-01 · completion unknown",
                "- Invalid (archived) · 2025-02-29 · completion unknown",
            ),
        )
    }

    @Test
    fun missingDisplayTextIdentifiesTheFieldAndHowToCompleteIt() = setup(object {
        val owner = Field("owner", null, frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-card.md", "# One")
    } exercise {
        filterFailure("owner", "team")
    } verify { message ->
        message.contains("Set 'missing' for field 'owner' to a fallback such as 'Unassigned'.")
            .assertIsEqualTo(true, message)
    }

    private fun configureSizes() {
        configure(listOf(Field("size", "1", frontmatterKey = "size")))
        writeCard("agents.d/work/CPL-1-small.md", "---\nsize: 2\n---\n# Small")
        writeCard("agents.d/work/CPL-2-limit.md", "---\nsize: 10\n---\n# Limit")
        writeCard("agents.d/work/CPL-3-unit.md", "---\nsize: 2 hours\n---\n# Unit")
        writeCard("agents.d/work/CPL-4-missing.md", "# Missing")
    }

    @Test
    fun lessThanExcludesBoundaryUnitsAndMissingValues() = setup(object {}) {
        configureSizes()
    } exercise {
        listFiltered("size", "10", "lt")
    } verify { report ->
        report.lines().drop(2).map { it.substringBefore(" · [") }.assertIsEqualTo(listOf("- Small · 2"))
    }

    @Test
    fun inclusiveUpperBoundMatchesEquivalentDecimals() = setup(object {}) {
        configureSizes()
    } exercise {
        listFiltered("size", "+002.00", "lte")
    } verify { report ->
        report.lines().drop(2).map { it.substringBefore(" · [") }.assertIsEqualTo(listOf("- Small · 2"))
    }

    @Test
    fun greaterThanLimitReturnsEmptyReport() = setup(object {}) {
        configureSizes()
    } exercise {
        listFiltered("size", "10", "gt")
    } verify { report ->
        report.assertIsEqualTo("**Active work cards (0)**\n\nNo work cards found.")
    }

    @Test
    fun inclusiveLowerBoundDistinguishesNegativeFractions() = setup(object {}) {
        configure(listOf(Field("size", "?", frontmatterKey = "size")))
        writeCard("agents.d/work/CPL-1-a.md", "---\nsize: -1.25000000000000001\n---\n# Below")
        writeCard("agents.d/work/CPL-2-b.md", "---\nsize: -1.25\n---\n# Equal")
        writeCard("agents.d/work/CPL-3-c.md", "---\nsize: 0\n---\n# Above")
    } exercise {
        listFiltered("size", "-1.250", "gte")
    } verify { report ->
        report.lines().drop(2).map { it.substringBefore(" · [") }
            .assertIsEqualTo(listOf("- Equal · -1.25", "- Above · 0"))
    }

    @Test
    fun rejectsUnknownFilterOperator() = setup(object {}) {
        configureSizes()
    } exercise {
        filterFailure("size", "2", "between")
    } verify { message ->
        message.contains("Unknown filter operator 'between'").assertIsEqualTo(true, message)
    }

    @Test
    fun rejectsNonDecimalThreshold() = setup(object {}) {
        configureSizes()
    } exercise {
        filterFailure("size", "2 hours", "gt")
    } verify { message ->
        message.contains("Expected a decimal filter value, got '2 hours'").assertIsEqualTo(true, message)
    }

    @Test
    fun filterUsesExactExtractedValueAndExcludesMissing() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-present.md", "---\nowner: none\n---\n# Present")
        writeCard("agents.d/work/CPL-2-missing.md", "# Missing")
        writeCard("agents.d/work/CPL-99999999999999999999-case.md", "---\nowner: None\n---\n# Different case")
    } exercise {
        listFiltered("owner", "none")
    } verify { report ->
        report.assertIsEqualTo("**Active work cards (1)**\n\n- Present · none · [`agents.d/work/CPL-1-present.md`](agents.d/work/CPL-1-present.md)")
    }

    @Test
    fun filterWithoutMatchesReturnsEmptyReport() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-card.md", "---\nowner: team\n---\n# One")
    } exercise {
        listFiltered("owner", "other")
    } verify { report ->
        report.assertIsEqualTo("**Active work cards (0)**\n\nNo work cards found.")
    }

    @Test
    fun unknownFilterFieldFails() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-card.md", "# One")
    } exercise {
        filterFailure("missing", "team")
    } verify { message ->
        message.contains("Unknown work card field 'missing'.").assertIsEqualTo(true, message)
    }

    @Test
    fun duplicateConfiguredNamesFail() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner, owner))
        writeCard("agents.d/work/CPL-1-card.md", "# One")
    } exercise {
        filterFailure("owner", "team")
    } verify { message ->
        message.contains("Duplicate work card field names.").assertIsEqualTo(true, message)
    }

    @Test
    fun fieldReportsCaptureFromLastMatchingLineInItsSection() = setup(object {
        val estimate = Field("estimate", "No estimate", section = "Time", pattern = "Estimate: (\\d+ \\w+)")
    }) {
        configure(listOf(estimate))
        writeCard(
            "agents.d/work/CPL-5-card.md",
            """
            |# CPL-5 — Card
            |Estimate: 9 weeks
            |## Time
            |Estimate: 2 hours
            |### Revisions
            |Estimate: 1 day
            |Unrelated line
            |## Execution log
            |Estimate: 4 weeks
            """.trimMargin(),
        )
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (1)**
                |
                |- CPL-5 — Card · 1 day · [`agents.d/work/CPL-5-card.md`](agents.d/work/CPL-5-card.md)
            """.trimMargin(),
        )
    }

    @Test
    fun cardWithoutMatchInSectionShowsMissingText() = setup(object {
        val estimate = Field("estimate", "No estimate recorded", section = "Time", pattern = "Estimate: (\\d+ \\w+)")
    }) {
        configure(listOf(estimate))
        writeCard("agents.d/work/CPL-1-no-section.md", "# One\nEstimate: 2 hours")
        writeCard("agents.d/work/CPL-2-no-match.md", "# Two\n## Time\nNot yet estimated.")
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (2)**
                |
                |- One · No estimate recorded · [`agents.d/work/CPL-1-no-section.md`](agents.d/work/CPL-1-no-section.md)
                |- Two · No estimate recorded · [`agents.d/work/CPL-2-no-match.md`](agents.d/work/CPL-2-no-match.md)
            """.trimMargin(),
        )
    }

    @Test
    fun patternWithoutCaptureGroupReportsWholeMatch() = setup(object {
        val estimate = Field("estimate", "No estimate", section = "Time", pattern = "\\d+ hours")
    }) {
        configure(listOf(estimate))
        writeCard("agents.d/work/CPL-4-card.md", "# Four\n## Time\nAbout 2 hours of work")
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (1)**
                |
                |- Four · 2 hours · [`agents.d/work/CPL-4-card.md`](agents.d/work/CPL-4-card.md)
            """.trimMargin(),
        )
    }

    @Test
    fun fieldsAppearInConfiguredOrderWithMarkdownEscaped() = setup(object {
        val owner = Field("owner", "none", section = "People", pattern = "Owner: (.+)")
        val estimate = Field("estimate", "none", section = "Time", pattern = "(?i)estimate: (.+)")
    }) {
        configure(listOf(owner, estimate))
        writeCard("agents.d/work/CPL-3-card.md", "# Three\n## Time\nESTIMATE: *2* hours\n## People\nOwner: [team]")
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (1)**
                |
                |- Three · \[team\] · \*2\* hours · [`agents.d/work/CPL-3-card.md`](agents.d/work/CPL-3-card.md)
            """.trimMargin(),
        )
    }

    @Test
    fun frontmatterKeyReportsTopLevelValueFromLeadingBlock() = setup(object {
        val estimate = Field("estimate", "No estimate", frontmatterKey = "estimate")
        val issue = Field("issue", "No issue", frontmatterKey = "issue")
    }) {
        configure(listOf(estimate, issue))
        writeCard(
            "agents.d/work/CPL-6-card.md",
            """
            |---
            |plan:
            |  estimate: 9 weeks
            |estimate: 2 hours
            |issue: "#12"
            |---
            |# Six
            |estimate: 4 weeks
            """.trimMargin(),
        )
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (1)**
                |
                |- Six · 2 hours · #12 · [`agents.d/work/CPL-6-card.md`](agents.d/work/CPL-6-card.md)
            """.trimMargin(),
        )
    }

    @Test
    fun frontmatterKeyOutsideLeadingBlockShowsMissingText() = setup(object {
        val estimate = Field("estimate", "No estimate", frontmatterKey = "estimate")
    }) {
        configure(listOf(estimate))
        writeCard("agents.d/work/CPL-1-body.md", "# One\nestimate: 2 hours")
        writeCard("agents.d/work/CPL-2-rule.md", "# Two\n---\nestimate: 1 day\n---")
        writeCard("agents.d/work/CPL-3-other-keys.md", "---\nowner: team\nestimate:\n---\n# Three")
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (3)**
                |
                |- One · No estimate · [`agents.d/work/CPL-1-body.md`](agents.d/work/CPL-1-body.md)
                |- Two · No estimate · [`agents.d/work/CPL-2-rule.md`](agents.d/work/CPL-2-rule.md)
                |- Three · No estimate · [`agents.d/work/CPL-3-other-keys.md`](agents.d/work/CPL-3-other-keys.md)
            """.trimMargin(),
        )
    }
}
