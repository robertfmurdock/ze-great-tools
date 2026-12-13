package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface IncomingReferencesTestSpec {
    var workspace: File
    fun configure(active: String = "agents.d/work", archived: String = "agents.d/work_completed")
    fun references(id: String): Outcome

    sealed interface Outcome {
        data class Report(val text: String) : Outcome
        data class Failure(val text: String) : Outcome
    }

    @BeforeTest
    fun createWorkspace() {
        workspace = createTempDirectory("work-card-references").toFile()
    }

    @AfterTest
    fun removeWorkspace() {
        workspace.deleteRecursively()
    }

    fun writeFile(path: String, content: String) {
        workspace.resolve(path).apply { parentFile.mkdirs() }.writeText(content)
    }

    @Test
    fun findsLinksAcrossWorkspaceIncludingPreviousLocation() = setup(object {}) {
        configure("docs/cards", "docs/done")
        writeFile("docs/done/TOOL-1-card.md", "# TOOL-1")
        writeFile("README.md", "See [old](docs/cards/TOOL-1-card.md#goal).")
        writeFile("docs/cards/TOOL-2-other.md", "[current](../done/TOOL-1-card.md)\n[root](/docs/done/TOOL-1-card.md#end)")
        writeFile("docs/done/TOOL-3-old.md", "[card](TOOL-1-card.md#outcome)")
    } exercise {
        references("TOOL-1")
    } verify { result ->
        result.assertIsEqualTo(
            Outcome.Report(
                "Incoming references to TOOL-1\n" +
                    "README.md:1 → docs/cards/TOOL-1-card.md#goal\n" +
                    "docs/cards/TOOL-2-other.md:1 → docs/done/TOOL-1-card.md\n" +
                    "docs/cards/TOOL-2-other.md:2 → docs/done/TOOL-1-card.md#end\n" +
                    "docs/done/TOOL-3-old.md:1 → docs/done/TOOL-1-card.md#outcome",
            ),
        )
    }

    @Test
    fun emptyReportNamesCardAndDescribesSearchResult() = setup(object {}) {
        configure()
        writeFile("agents.d/work/TOOL-1-card.md", "# TOOL-1")
        writeFile("README.md", "[external](https://example.com/agents.d/work/TOOL-1-card.md)\n[anchor](#goal)")
        writeFile(".hidden/note.md", "[card](/agents.d/work/TOOL-1-card.md)")
        writeFile("build/note.md", "[card](/agents.d/work/TOOL-1-card.md)")
    } exercise { references("TOOL-1") } verify { result ->
        result.assertIsEqualTo(Outcome.Report("Incoming references to TOOL-1\nNo matching Markdown links found."))
    }

    @Test
    fun configuredCardDirectoriesAreSearchedEvenWhenHidden() = setup(object {}) {
        configure(".cards/active", ".cards/archive")
        writeFile(".cards/active/TOOL-1-card.md", "# TOOL-1")
        writeFile(".cards/archive/TOOL-2-card.md", "[card](../active/TOOL-1-card.md)")
    } exercise { references("TOOL-1") } verify { result ->
        result.assertIsEqualTo(
            Outcome.Report(
                "Incoming references to TOOL-1\n.cards/archive/TOOL-2-card.md:1 → .cards/active/TOOL-1-card.md",
            ),
        )
    }

    @Test
    fun missingCardReportsLookupFailure() = setup(object {}) {
        configure()
    } exercise { references("TOOL-1") } verify { result ->
        ((result as? Outcome.Failure)?.text?.contains("No work card TOOL-1 in agents.d/work or agents.d/work_completed."))
            .assertIsEqualTo(true)
    }

    @Test
    fun malformedCardReportsLookupFailure() = setup(object {}) {
        configure()
    } exercise { references("65") } verify { result ->
        ((result as? Outcome.Failure)?.text?.contains("'65' is not a work card ID."))
            .assertIsEqualTo(true)
    }

    @Test
    fun ambiguousCardReportsLookupFailure() = setup(object {}) {
        configure()
        writeFile("agents.d/work/TOOL-1-card.md", "# TOOL-1")
        writeFile("agents.d/work_completed/TOOL-1-card.md", "# TOOL-1")
    } exercise { references("TOOL-1") } verify { result ->
        ((result as? Outcome.Failure)?.text?.contains("Multiple work cards match TOOL-1:"))
            .assertIsEqualTo(true)
    }
}
