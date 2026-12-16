package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Behavior every work card adapter shares. Each adapter runs [explain] through its own entry point and
 * reports either the printed report or the text of its normal error channel.
 */
interface ExplainWorkCardTestSpec {
    var workspace: TestWorkspace

    fun configure(settings: WorkCardSettings)
    fun explain(cardId: String): ExplainOutcome

    data class WorkCardSettings(
        val activeDirectory: String? = null,
        val archivedDirectory: String? = null,
        val section: String? = null,
    )

    sealed interface ExplainOutcome {
        data class Report(val text: String) : ExplainOutcome
        data class Failure(val output: String) : ExplainOutcome
    }

    @BeforeTest
    fun createWorkspace() {
        workspace = TestWorkspace()
    }

    @AfterTest
    fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    fun writeFile(path: String, content: String) {
        workspace.resolve(path).writeText(content)
    }

    @Test
    fun selectedSectionKeepsNestedLinesAndOnlyTheirLocalReferences() = setup(object {
        val settings = WorkCardSettings(section = "delivery plan")
    }) {
        configure(settings)
        writeFile(
            "agents.d/work/TOOL-7-card.md",
            """
            # TOOL-7
            [before](before.md)
            ### Delivery Plan ###
            Start here.

            #### Details
            See [notes](notes.md).
            ### Next
            [after](after.md)
            """.trimIndent(),
        )
    } exercise {
        explain("TOOL-7")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report(
                """
                TOOL-7 (active) — agents.d/work/TOOL-7-card.md
                3 | ### Delivery Plan ###
                4 | Start here.
                5 |
                6 | #### Details
                7 | See [notes](notes.md).

                Local references (card line → target)
                7 → agents.d/work/notes.md
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun missingSectionNamesTheCardAndRequestedHeading() = setup(object {
        val settings = WorkCardSettings(section = "Plan")
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-7-card.md", "# TOOL-7\n## Planning")
    } exercise {
        explain("TOOL-7")
    } verify { outcome ->
        outcome.assertFailureContains("No section 'Plan' in agents.d/work/TOOL-7-card.md.")
    }

    @Test
    fun ambiguousSectionReportsAllMatchingLinesAcrossLevels() = setup(object {
        val settings = WorkCardSettings(section = "Plan")
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-7-card.md", "# TOOL-7\n## Plan\n### Details\n###### PLAN")
    } exercise {
        explain("TOOL-7")
    } verify { outcome ->
        outcome.assertFailureContains("Multiple sections named 'Plan' in agents.d/work/TOOL-7-card.md at lines 2, 4.")
    }

    @Test
    fun fencedHeadingsStayInTheSectionUntilTheParentLevelResumes() = setup(object {
        val settings = WorkCardSettings(section = "Example")
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-7-card.md", "# TOOL-7\n## Example\n~~~~md\n## Example\n~~~~\nDone\n# Appendix")
    } exercise {
        explain("TOOL-7")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report(
                """
                TOOL-7 (active) — agents.d/work/TOOL-7-card.md
                2 | ## Example
                3 | ~~~~md
                4 | ## Example
                5 | ~~~~
                6 | Done
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun blankSectionCannotSelectAnEmptyHeading() = setup(object {
        val settings = WorkCardSettings(section = " ")
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-7-card.md", "# TOOL-7\n##\nText")
    } exercise {
        explain("TOOL-7")
    } verify { outcome ->
        outcome.assertFailureContains("Supply a nonblank section name.")
    }

    @Test
    fun activeCardReportNumbersLinesAndListsLocalReferences() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile(
            "agents.d/work/TOOL-7-active-card.md",
            """
            # TOOL-7 — Active card

            See [archived](../work_completed/TOOL-3-old.md#outcome), [build](<../../build.gradle.kts>) and [notes](<notes(v2).md#goal>).
            Ignore [site](https://example.com), [root](/etc/hosts), [outside](../../../elsewhere.md), and [anchor](#goal).
            """.trimIndent(),
        )
    } exercise {
        explain("TOOL-7")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report(
                """
                TOOL-7 (active) — agents.d/work/TOOL-7-active-card.md
                1 | # TOOL-7 — Active card
                2 |
                3 | See [archived](../work_completed/TOOL-3-old.md#outcome), [build](<../../build.gradle.kts>) and [notes](<notes(v2).md#goal>).
                4 | Ignore [site](https://example.com), [root](/etc/hosts), [outside](../../../elsewhere.md), and [anchor](#goal).

                Local references (card line → target)
                3 → agents.d/work_completed/TOOL-3-old.md#outcome
                3 → build.gradle.kts
                3 → agents.d/work/notes(v2).md#goal
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun archivedCardWithoutLocalReferencesOmitsReferenceSection() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work_completed/TOOL-3-old.md", "# TOOL-3 — Old\nSee [site](https://example.com).")
    } exercise {
        explain("TOOL-3")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report(
                """
                TOOL-3 (archived) — agents.d/work_completed/TOOL-3-old.md
                1 | # TOOL-3 — Old
                2 | See [site](https://example.com).
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun lookupIgnoresCaseAndReportsIdAsFileNamesIt() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work/Proj-65-card.md", "# Proj-65")
    } exercise {
        explain(" PROJ-65 ")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report("Proj-65 (active) — agents.d/work/Proj-65-card.md\n1 | # Proj-65"),
        )
    }

    @Test
    fun inputWithoutPrefixAndNumberIsMalformed() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-65-card.md", "# TOOL-65")
    } exercise {
        explain("65")
    } verify { outcome ->
        outcome.assertFailureContains("'65' is not a work card ID. Expected a prefix and number, for example TOOL-65.")
    }

    @Test
    fun idMatchesWholeNumberOnly() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-65-card.md", "# TOOL-65")
    } exercise {
        explain("TOOL-6")
    } verify { outcome ->
        outcome.assertFailureContains("No work card TOOL-6 in agents.d/work or agents.d/work_completed.")
    }

    @Test
    fun cardInBothLocationsIsAmbiguous() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-5-new.md", "# TOOL-5")
        writeFile("agents.d/work_completed/TOOL-5-old.md", "# TOOL-5")
    } exercise {
        explain("TOOL-5")
    } verify { outcome ->
        outcome.assertFailureContains(
            "Multiple work cards match TOOL-5: agents.d/work/TOOL-5-new.md, agents.d/work_completed/TOOL-5-old.md",
        )
    }

    @Test
    fun configuredLayoutIsUsed() = setup(object {
        val settings = WorkCardSettings(activeDirectory = "docs/cards", archivedDirectory = "docs/done")
    }) {
        configure(settings)
        writeFile("agents.d/work/PROJ-2-ignored.md", "# Wrong location")
        writeFile("docs/done/PROJ-2-shipped.md", "# PROJ-2\n[readme](../README.md)")
    } exercise {
        explain("PROJ-2")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report(
                """
                PROJ-2 (archived) — docs/done/PROJ-2-shipped.md
                1 | # PROJ-2
                2 | [readme](../README.md)

                Local references (card line → target)
                2 → docs/README.md
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun missingCardNamesConfiguredLocations() = setup(object {
        val settings = WorkCardSettings(activeDirectory = "docs/cards", archivedDirectory = "docs/done")
    }) {
        configure(settings)
    } exercise {
        explain("TOOL-9")
    } verify { outcome ->
        outcome.assertFailureContains("No work card TOOL-9 in docs/cards or docs/done.")
    }

    fun ExplainOutcome.assertFailureContains(message: String) {
        (this as? ExplainOutcome.Failure)
            ?.output
            ?.contains(message)
            .assertIsEqualTo(true, "Expected a failure containing <$message> but was <$this>")
    }
}
