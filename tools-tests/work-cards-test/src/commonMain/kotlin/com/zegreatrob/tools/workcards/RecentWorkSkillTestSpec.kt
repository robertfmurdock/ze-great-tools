package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.runProcess
import kotlin.test.Test

interface RecentWorkSkillTestSpec : WorkCardsSkillTestSpec {
    fun configureCards(workspace: TestWorkspace, active: String, archived: String)
    fun runExample(workspace: TestWorkspace, command: String): String

    @Test
    fun exportedExamplesTraceLatestArchiveEntryFromAShortListToActiveWorkInBothDirections() = setup(object {
        val workspace = TestWorkspace()
    }) {
        workspace.resolve("past/ART-1-old.md").writeText("# ART-1")
        workspace.resolve("past/ART-9-old.md").writeText("# ART-9")
        workspace.resolve("queue/ART-6-release.md").writeText("# ART-6\n[Check](../queue/ART-4-check.md)")
        workspace.resolve("queue/ART-4-check.md").writeText("# ART-4\nCheck the package.")
        workspace.resolve("queue/ART-8-docs.md").writeText("# ART-8\n[Release](../past/ART-6-release.md)\nUpdate the guide.")
        workspace.resolve("notes.md").writeText("[Release](past/ART-6-release.md)")
        runProcess(listOf("git", "init"), workspace.path)
        workspace.snapshot("2026-01-01")
        runProcess(listOf("git", "mv", "queue/ART-6-release.md", "past"), workspace.path)
        workspace.snapshot("2026-01-02")
    } exercise {
        val examples = exportSkill(workspace).lines().filter { it.startsWith("    ") }.map { it.trim() }
        configureCards(workspace, "queue", "past")
        fun report(example: String) = runExample(workspace, example)
        val recent = examples.single { "entered" in it }
        val explain = examples.single { "explain" in it && "--section" !in it }
        val references = examples.single { "references" in it.lowercase() }
        object {
            val archive = report(recent)
            val latestId = archive.lines().first { it.startsWith("- ") }.removePrefix("- ").substringBefore(" · ")
            val release = report(explain.replace("ART-7", latestId))
            val incoming = report(references.replace("ART-7", latestId))
            val check = report(explain.replace("ART-7", "ART-4"))
            val docs = report(explain.replace("ART-7", "ART-8"))
            val shallow = run {
                workspace.resolve(".git/shallow").writeText(runProcess(listOf("git", "rev-parse", "HEAD"), workspace.path))
                report(recent)
            }
        }
    } verifyAnd { reports ->
        reports.archive.lines().first().assertIsEqualTo("**Archived work cards (3)** — showing 2. Use --limit=all for all matches.")
        reports.archive.lines().filter { it.startsWith("- ") }.map { it.substringBefore(" · [") }
            .assertIsEqualTo(listOf("- ART-6", "- ART-1"))
        reports.latestId.assertIsEqualTo("ART-6")
        reports.release.lines().last().assertIsEqualTo("2 → queue/ART-4-check.md")
        reports.incoming.lines().drop(1).assertIsEqualTo(
            listOf("notes.md:1 → past/ART-6-release.md", "queue/ART-8-docs.md:2 → past/ART-6-release.md"),
        )
        reports.check.assertIsEqualTo("ART-4 (active) — queue/ART-4-check.md\n1 | # ART-4\n2 | Check the package.")
        reports.docs.lines().first().assertIsEqualTo("ART-8 (active) — queue/ART-8-docs.md")
        reports.docs.lines()[3].assertIsEqualTo("3 | Update the guide.")
        reports.shallow.lines().filter { it.startsWith("- ") }.map { it.substringBefore(" · [") }
            .assertIsEqualTo(listOf("- ART-1 · entered unknown", "- ART-6 · entered unknown"))
    } teardown {
        workspace.deleteRecursively()
    }
}

private fun TestWorkspace.snapshot(date: String) {
    runProcess(listOf("git", "add", "queue", "past", "notes.md"), path)
    runProcess(
        listOf("git", "-c", "commit.gpgsign=false", "-c", "user.name=Fixture", "-c", "user.email=test@example.org", "commit", "-m", date),
        path,
        mapOf("GIT_COMMITTER_DATE" to "${date}T12:00:00Z"),
    )
}
