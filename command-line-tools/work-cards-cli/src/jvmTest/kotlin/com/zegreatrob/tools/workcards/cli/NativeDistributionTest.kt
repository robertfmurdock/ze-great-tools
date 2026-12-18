package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.tools.cli.NativeArchiveSpec
import java.io.File
import kotlin.test.Test

class NativeDistributionTest : NativeArchiveSpec("work-cards") {
    @Test
    fun explainLinksToArchivedCard() = compare("explain", "TOOL-1", arrange = { cards() }) {
        output.contains("past/TOOL-2-old.md").assertIsEqualTo(true)
    }

    @Test
    fun referencesFromActiveCard() = compare("references", "TOOL-2", arrange = { cards() }) {
        output.contains("now/TOOL-1-new.md:3").assertIsEqualTo(true)
    }

    @Test
    fun listAll() = compare("list", "--status=all", arrange = { cards() }) {
        output.contains("TOOL-1").assertIsEqualTo(true)
        output.contains("TOOL-2").assertIsEqualTo(true)
    }

    @Test
    fun nextIncludesArchive() = compare("next", "--prefix=TOOL", arrange = { cards() }) {
        output.trim().assertIsEqualTo("TOOL-3")
    }

    @Test
    fun example() = compare("example", arrange = { cards() }) { output.contains("Café").assertIsEqualTo(true) }

    @Test
    fun skill() = compare("skill") { output.contains("work-cards explain ART-7").assertIsEqualTo(true) }

    @Test
    fun help() = compare("--help") { output.contains("references").assertIsEqualTo(true) }

    private fun File.cards() {
        resolve(".work-cards").writeText("""{"activeDirectory":"now","archivedDirectory":"past","exampleFile":"now/TOOL-1-new.md"}""")
        resolve("now").mkdir()
        resolve("past").mkdir()
        resolve("now/TOOL-1-new.md").writeText("# TOOL-1 — Café\n\n[Old](../past/TOOL-2-old.md)")
        resolve("past/TOOL-2-old.md").writeText("# TOOL-2 — Old")
    }
}
