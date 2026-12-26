package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface CheckWorkCardsTestSpec {
    var workspace: TestWorkspace

    data class Rule(val field: String, val onMissing: String, val status: String, val reason: String, val fromId: String? = null)

    /** Successful JSON report, with warnings treated as errors where supported. */
    fun checkCards(fields: List<Field>, rules: List<Rule>): String

    @BeforeTest fun createWorkspace() {
        workspace = TestWorkspace()
    }

    @AfterTest fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    @Test
    fun reportsBlankAndAbsentEstimatesButAcceptsLiteralFallbackText() = setup(object {
        val estimate = Field("estimate", "Unestimated", frontmatterKey = "estimate")
        val rule = Rule("estimate", "report", "active", "Estimate before starting.")
    }) {
        workspace.resolve("agents.d/work/CPL-5-a.md").writeText("---\nestimate: \"   \"\n---")
        workspace.resolve("agents.d/work/CPL-6-b.md").writeText("---\nestimate: Unestimated\n---")
        workspace.resolve("agents.d/work/CPL-7-c.md").writeText("# Missing")
    } exercise {
        checkCards(listOf(estimate), listOf(rule))
    } verify { report ->
        report.assertIsEqualTo(
            """[{"id":"CPL-5","path":"agents.d/work/CPL-5-a.md","field":"estimate","reason":"Estimate before starting.","response":"report"},""" +
                """{"id":"CPL-7","path":"agents.d/work/CPL-7-c.md","field":"estimate","reason":"Estimate before starting.","response":"report"}]""",
        )
    }

    @Test
    fun checksArchivedCardsFromTheInclusiveNumberWithinOnePrefix() = setup(object {
        val review = Field("review", "Unknown", section = "Outcome", pattern = "^Reviewer: (.*)$")
        val rule = Rule("review", "report", "archived", "Name the reviewer.", fromId = "ART-30")
    }) {
        workspace.resolve("agents.d/work/ART-31-active.md").writeText("# In progress")
        workspace.resolve("agents.d/work_completed/ART-9-old.md").writeText("# Before adoption")
        workspace.resolve("agents.d/work_completed/APP-31-other.md").writeText("# Another prefix")
        workspace.resolve("agents.d/work_completed/ART-30-first.md").writeText("## Outcome\nReviewer:   ")
        workspace.resolve("agents.d/work_completed/ART-32-done.md").writeText("## Outcome\nReviewer: Sam")
        workspace.resolve("agents.d/work_completed/ART-100-later.md").writeText("# No review")
    } exercise {
        checkCards(listOf(review), listOf(rule))
    } verify { report ->
        report.assertIsEqualTo(
            """[{"id":"ART-30","path":"agents.d/work_completed/ART-30-first.md","field":"review","reason":"Name the reviewer.","response":"report"},""" +
                """{"id":"ART-100","path":"agents.d/work_completed/ART-100-later.md","field":"review","reason":"Name the reviewer.","response":"report"}]""",
        )
    }
}
