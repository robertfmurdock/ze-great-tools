package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Behavior every work card adapter shares. Each adapter runs [explain] through its own entry point and
 * reports either the printed report or the text of its normal error channel.
 */
interface ExplainWorkCardTestSpec {
    var workspace: File

    fun configure(settings: WorkCardSettings)
    fun explain(cardId: String): ExplainOutcome

    data class WorkCardSettings(
        val activeDirectory: String? = null,
        val archivedDirectory: String? = null,
        val idPrefix: String? = null,
        val idAliases: List<String> = emptyList(),
        val guidance: String? = null,
    )

    sealed interface ExplainOutcome {
        data class Report(val text: String) : ExplainOutcome
        data class Failure(val output: String) : ExplainOutcome
    }

    @BeforeTest
    fun createWorkspace() {
        workspace = createTempDirectory("work-cards").toFile()
    }

    @AfterTest
    fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    fun writeFile(path: String, content: String) = workspace.resolve(path).apply {
        parentFile.mkdirs()
        writeText(content)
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

            See [archived](../work_completed/TOOL-3-old.md#outcome) and [build](<../../build.gradle.kts>).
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
                3 | See [archived](../work_completed/TOOL-3-old.md#outcome) and [build](<../../build.gradle.kts>).
                4 | Ignore [site](https://example.com), [root](/etc/hosts), [outside](../../../elsewhere.md), and [anchor](#goal).

                Local references (card line → target)
                3 → agents.d/work_completed/TOOL-3-old.md#outcome
                3 → build.gradle.kts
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
    fun lookupIgnoresCaseAndReportsCanonicalId() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-65-card.md", "# TOOL-65")
    } exercise {
        explain(" tool-65 ")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report("TOOL-65 (active) — agents.d/work/TOOL-65-card.md\n1 | # TOOL-65"),
        )
    }

    @Test
    fun configuredAliasResolvesToCanonicalId() = setup(object {
        val settings = WorkCardSettings(idAliases = listOf("TOOLS"))
    }) {
        configure(settings)
        writeFile("agents.d/work_completed/TOOL-65-card.md", "# TOOL-65")
    } exercise {
        explain("TOOLS-65")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report("TOOL-65 (archived) — agents.d/work_completed/TOOL-65-card.md\n1 | # TOOL-65"),
        )
    }

    @Test
    fun unconfiguredAliasIsMalformed() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-65-card.md", "# TOOL-65")
    } exercise {
        explain("TOOLS-65")
    } verify { outcome ->
        outcome.assertFailureContains("'TOOLS-65' is not a work card ID. Expected TOOL-<number>.")
    }

    @Test
    fun idWithLeadingZeroIsMalformed() = setup(object {
        val settings = WorkCardSettings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-65-card.md", "# TOOL-65")
    } exercise {
        explain("TOOL-065")
    } verify { outcome ->
        outcome.assertFailureContains("'TOOL-065' is not a work card ID. Expected TOOL-<number>.")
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
    fun configuredLayoutPrefixAndGuidanceAreUsed() = setup(object {
        val settings = WorkCardSettings(
            activeDirectory = "docs/cards",
            archivedDirectory = "docs/done",
            idPrefix = "PROJ",
            guidance = "Read docs/README.md first.",
        )
    }) {
        configure(settings)
        writeFile("agents.d/work/PROJ-2-ignored.md", "# Wrong location")
        writeFile("docs/done/PROJ-2-shipped.md", "# PROJ-2\n[readme](../README.md)")
    } exercise {
        explain("proj-2")
    } verify { outcome ->
        outcome.assertIsEqualTo(
            ExplainOutcome.Report(
                """
                PROJ-2 (archived) — docs/done/PROJ-2-shipped.md
                1 | # PROJ-2
                2 | [readme](../README.md)

                Local references (card line → target)
                2 → docs/README.md

                Read docs/README.md first.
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
