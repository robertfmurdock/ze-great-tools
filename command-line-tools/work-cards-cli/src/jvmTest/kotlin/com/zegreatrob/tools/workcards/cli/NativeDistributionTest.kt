package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.NativeArchiveSpec
import java.io.File
import kotlin.test.Test

class NativeDistributionTest : NativeArchiveSpec("work-cards") {
    @Test
    fun explainLinksToArchivedCard() = setup(workspace) {
        linkActiveCardToArchivedCard()
    } exercise {
        runJvmAndNative("explain", "TOOL-1")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("past/TOOL-2-old.md").assertIsEqualTo(true)
    }

    @Test
    fun referencesIdentifyTheActiveCardAndLineLinkingToTheArchive() = setup(workspace) {
        linkActiveCardToArchivedCard()
    } exercise {
        runJvmAndNative("references", "TOOL-2")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("now/TOOL-1-new.md:3").assertIsEqualTo(true)
    }

    @Test
    fun listWithAllStatusesIncludesActiveAndArchivedCards() = setup(workspace) {
        linkActiveCardToArchivedCard()
    } exercise {
        runJvmAndNative("list", "--status=all")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("TOOL-1").assertIsEqualTo(true)
        runs.native.output.contains("TOOL-2").assertIsEqualTo(true)
    }

    @Test
    fun nextSkipsIdsAlreadyUsedInTheArchive() = setup(workspace) {
        linkActiveCardToArchivedCard()
    } exercise {
        runJvmAndNative("next", "--prefix=TOOL")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.trim().assertIsEqualTo("TOOL-3")
    }

    @Test
    fun examplePreservesAccentsInTheConfiguredCardTitle() = setup(workspace) {
        linkActiveCardToArchivedCard()
    } exercise {
        runJvmAndNative("example")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("Café").assertIsEqualTo(true)
    }

    @Test
    fun exampleReplacesMalformedUtf8AndKeepsSurroundingText() = setup(workspace) {
        resolve("example.md").writeBytes("Café ".toByteArray() + 0xff.toByte() + " fin".toByteArray())
    } exercise {
        runJvmAndNative("example", "--example-file=example.md", "--format=markdown")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.trimEnd().assertIsEqualTo("Café \uFFFD fin")
    }

    @Test
    fun skillShowsHowToExplainACardWithoutWorkspaceSettings() = setup(workspace) exercise {
        runJvmAndNative("skill")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("work-cards explain ART-7").assertIsEqualTo(true)
    }

    @Test
    fun relocatedHelpListsTheReferencesCommand() = setup(workspace) exercise {
        runJvmAndNative("--help")
    } verify { runs ->
        runs.assertSuccessMatchingJvm()
        runs.native.output.contains("references").assertIsEqualTo(true)
    }

    private fun File.linkActiveCardToArchivedCard() {
        resolve(".work-cards").writeText("""{"activeDirectory":"now","archivedDirectory":"past","exampleFile":"now/TOOL-1-new.md"}""")
        resolve("now").mkdir()
        resolve("past").mkdir()
        resolve("now/TOOL-1-new.md").writeText("# TOOL-1 — Café\n\n[Old](../past/TOOL-2-old.md)")
        resolve("past/TOOL-2-old.md").writeText("# TOOL-2 — Old")
    }
}
