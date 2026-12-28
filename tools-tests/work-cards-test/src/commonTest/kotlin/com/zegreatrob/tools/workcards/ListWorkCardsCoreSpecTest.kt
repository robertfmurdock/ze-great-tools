package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Outcome
import com.zegreatrob.tools.workcards.ListWorkCardsTestSpec.Settings
import kotlin.test.Test

class ListWorkCardsCoreSpecTest : ListWorkCardsTestSpec {
    override lateinit var workspace: TestWorkspace
    private lateinit var settings: Settings

    @Test
    fun rejectsLimitsThatCannotSpecifyAPositiveRowCount() = setup(object {
        val invalid = listOf("0", "-1", "2.5", "2147483648")
    }) exercise {
        invalid.map { value -> runCatching { workCardLimit(value) }.exceptionOrNull()?.message }
    } verify { errors ->
        errors.assertIsEqualTo(invalid.map { "Use a positive integer or all for --limit. Received '$it'." })
    }

    @Test
    fun limitedReportOnlyTruncatesWhenMoreMatchesRemain() = setup(object {
        val status = WorkCardListStatus.ACTIVE
        val owner = WorkCardField.from("owner", "?", section = null, pattern = null, frontmatterKey = "owner")
    }) {
        configure(Settings())
        writeFile("agents.d/work/ART-1-other.md", "# Other")
        writeFile("agents.d/work/ART-2-first.md", "---\nowner: team\n---\n# First")
        writeFile("agents.d/work/ART-3-second.md", "---\nowner: team\n---\n# Second")
    } exercise {
        val matches = layout().listWorkCards(status, listOf(owner), workCardFilter("owner", "team", null))
        object {
            val first = matches.toText(status, limit = 1)
            val full = matches.toText(status)
            val uncut = listOf("2", "3", "all").map { matches.toText(status, limit = workCardLimit(it)) }
            val empty = emptyList<ListedWorkCard>().toText(status, limit = 1)
        }
    } verify { reports ->
        reports.first.assertIsEqualTo(
            "**Active work cards (2)** — showing 1. Use --limit=all for all matches.\n\n" +
                "- First · team · [`agents.d/work/ART-2-first.md`](agents.d/work/ART-2-first.md)",
        )
        reports.uncut.assertIsEqualTo(List(3) { reports.full })
        reports.empty.assertIsEqualTo("**Active work cards (0)**\n\nNo work cards found.")
    }

    override fun configure(settings: Settings) {
        this.settings = settings
    }

    override fun list(status: String?): Outcome = try {
        val selection = WorkCardListStatus.valueOf((status ?: "active").uppercase())
        Outcome.Report(layout().listWorkCards(selection).toText(selection))
    } catch (failure: Exception) {
        Outcome.Failure(failure.message.orEmpty())
    }

    private fun layout() = WorkCardLayout(
        WorkspaceFile(workspace.path),
        settings.activeDirectory ?: WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
        settings.archivedDirectory ?: WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
    )
}
