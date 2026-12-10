package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface ListWorkCardsTestSpec {
    var workspace: File
    fun configure(settings: Settings)
    fun list(status: String? = null): Outcome

    data class Settings(val activeDirectory: String? = null, val archivedDirectory: String? = null)
    sealed interface Outcome {
        data class Report(val text: String) : Outcome
        data class Failure(val output: String) : Outcome
    }

    @BeforeTest fun createWorkspace() {
        workspace = createTempDirectory("work-cards").toFile()
    }

    @AfterTest fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    fun writeFile(path: String, content: String) {
        workspace.resolve(path).apply { parentFile.mkdirs() }.writeText(content)
    }

    @Test
    fun defaultsToActiveAndSortsByNumericCardNumber() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-100-last.md", "# Hundred")
        writeFile("agents.d/work/TOOL-10-middle.md", "# Ten")
        writeFile("agents.d/work/TOOL-9-first.md", "# Nine")
        writeFile("agents.d/work/README.md", "# Ignore")
        writeFile("agents.d/work/TOOL-x-notes.md", "# Ignore")
        writeFile("agents.d/work/PROJ-10-card.md", "# Project")
        writeFile("agents.d/work/TOOL-1.txt", "# Ignore")
        writeFile("agents.d/work/subdir/TOOL-2-card.md", "# Ignore")
        writeFile("agents.d/work_completed/TOOL-1-old.md", "# Archived")
    } exercise {
        list()
    } verify { outcome ->
        outcome.assertReport(
            """**Active work cards (4)**
                |
                |- Nine · [`agents.d/work/TOOL-9-first.md`](agents.d/work/TOOL-9-first.md)
                |- Project · [`agents.d/work/PROJ-10-card.md`](agents.d/work/PROJ-10-card.md)
                |- Ten · [`agents.d/work/TOOL-10-middle.md`](agents.d/work/TOOL-10-middle.md)
                |- Hundred · [`agents.d/work/TOOL-100-last.md`](agents.d/work/TOOL-100-last.md)
            """.trimMargin(),
        )
    }

    @Test
    fun archivedListsOnlyArchivedCards() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-5-new.md", "# New")
        writeFile("agents.d/work_completed/TOOL-5-old.md", "# Old")
        writeFile("agents.d/work_completed/PROJ-2-shipped.md", "# Shipped")
    } exercise {
        list("archived")
    } verify { outcome ->
        outcome.assertReport(
            """**Archived work cards (2)**
                |
                |- Shipped · [`agents.d/work_completed/PROJ-2-shipped.md`](agents.d/work_completed/PROJ-2-shipped.md)
                |- Old · [`agents.d/work_completed/TOOL-5-old.md`](agents.d/work_completed/TOOL-5-old.md)
            """.trimMargin(),
        )
    }

    @Test
    fun allListsBothDirectoriesAndDuplicateIds() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-5-new.md", "# New")
        writeFile("agents.d/work_completed/TOOL-5-old.md", "# Old")
        writeFile("agents.d/work_completed/PROJ-2-shipped.md", "# Shipped")
    } exercise {
        list("all")
    } verify { outcome ->
        outcome.assertReport(
            """**All work cards (3)**
                |
                |- Shipped (archived) · [`agents.d/work_completed/PROJ-2-shipped.md`](agents.d/work_completed/PROJ-2-shipped.md)
                |- New (active) · [`agents.d/work/TOOL-5-new.md`](agents.d/work/TOOL-5-new.md)
                |- Old (archived) · [`agents.d/work_completed/TOOL-5-old.md`](agents.d/work_completed/TOOL-5-old.md)
            """.trimMargin(),
        )
    }

    @Test
    fun titleFallsBackToFilename() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-2-no-heading.md", "Just text")
    } exercise {
        list()
    } verify { card ->
        card.assertReport("**Active work cards (1)**\n\n- TOOL-2-no-heading.md · [`agents.d/work/TOOL-2-no-heading.md`](agents.d/work/TOOL-2-no-heading.md)")
    }

    @Test
    fun titleSkipsFrontmatterComments() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-3-frontmatter.md", "---\n# reviewed by platform\nowner: team\n---\n# Real title")
    } exercise {
        list()
    } verify { outcome ->
        outcome.assertReport("**Active work cards (1)**\n\n- Real title · [`agents.d/work/TOOL-3-frontmatter.md`](agents.d/work/TOOL-3-frontmatter.md)")
    }

    @Test
    fun titlePunctuationIsEscapedAndLinkTargetsWithSpacesOrParenthesesAreWrapped() = setup(object {
        val settings = Settings("docs/cards(active)", "docs/cards done")
    }) {
        configure(settings)
        writeFile(
            "docs/cards(active)/TOOL-99-fixture.md",
            "# Escape *stars*, back\\slashes, [brackets], `ticks`, <tags> & a|pipe ~",
        )
        writeFile("docs/cards done/TOOL-100-plain.md", "# Plain")
    } exercise {
        list("all")
    } verify { outcome ->
        outcome.assertReport(
            """**All work cards (2)**
                |
                |- Escape \*stars\*, back\\slashes, \[brackets\], \`ticks\`, \<tags\> \& a|pipe \~ (active) · [`docs/cards(active)/TOOL-99-fixture.md`](<docs/cards(active)/TOOL-99-fixture.md>)
                |- Plain (archived) · [`docs/cards done/TOOL-100-plain.md`](<docs/cards done/TOOL-100-plain.md>)
            """.trimMargin(),
        )
    }

    @Test
    fun leadingBlockMarkersInTitlesAreEscaped() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
        writeFile("agents.d/work/TOOL-1-heading.md", "# # Heading")
        writeFile("agents.d/work/TOOL-2-dash.md", "# - Dash")
        writeFile("agents.d/work/TOOL-3-plus.md", "# + Plus")
        writeFile("agents.d/work/TOOL-4-dot.md", "# 1. Numbered")
        writeFile("agents.d/work/TOOL-5-paren.md", "# 2) Numbered")
    } exercise {
        list()
    } verify { outcome ->
        outcome.assertReport(
            """**Active work cards (5)**
                |
                |- \# Heading · [`agents.d/work/TOOL-1-heading.md`](agents.d/work/TOOL-1-heading.md)
                |- \- Dash · [`agents.d/work/TOOL-2-dash.md`](agents.d/work/TOOL-2-dash.md)
                |- \+ Plus · [`agents.d/work/TOOL-3-plus.md`](agents.d/work/TOOL-3-plus.md)
                |- 1\. Numbered · [`agents.d/work/TOOL-4-dot.md`](agents.d/work/TOOL-4-dot.md)
                |- 2\) Numbered · [`agents.d/work/TOOL-5-paren.md`](agents.d/work/TOOL-5-paren.md)
            """.trimMargin(),
        )
    }

    @Test
    fun emptyDirectoryHasCountZero() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
        workspace.resolve("agents.d/work").mkdirs()
    } exercise {
        list()
    } verify { outcome ->
        outcome.assertReport("**Active work cards (0)**\n\nNo work cards found.")
    }

    @Test
    fun configuredDirectoriesAreUsedAndMissingSelectedDirectoryFails() = setup(object {
        val settings = Settings("docs/cards", "docs/done")
    }) {
        configure(settings)
        writeFile("docs/cards/TOOL-2-configured.md", "# Configured")
    } exercise {
        list()
    } verify { outcome ->
        outcome.assertReport("**Active work cards (1)**\n\n- Configured · [`docs/cards/TOOL-2-configured.md`](docs/cards/TOOL-2-configured.md)")
    }

    @Test
    fun missingSelectedDirectoryNamesItsPath() = setup(object {
        val settings = Settings(activeDirectory = "docs/cards")
    }) {
        configure(settings)
    } exercise {
        list()
    } verify { outcome ->
        outcome.assertFailureContains("docs/cards")
    }

    @Test
    fun unknownStatusFails() = setup(object {
        val settings = Settings()
    }) {
        configure(settings)
    } exercise {
        list("pending")
    } verify { it.assertFailure() }

    fun Outcome.assertReport(expected: String) = (this as? Outcome.Report)?.text
        .assertIsEqualTo(expected, "Expected report but was <$this>")

    fun Outcome.assertFailureContains(text: String) = (this as? Outcome.Failure)?.output?.contains(text)
        .assertIsEqualTo(true, "Expected failure containing <$text> but was <$this>")

    fun Outcome.assertFailure() = (this is Outcome.Failure).assertIsEqualTo(true, "Expected failure but was <$this>")
}
