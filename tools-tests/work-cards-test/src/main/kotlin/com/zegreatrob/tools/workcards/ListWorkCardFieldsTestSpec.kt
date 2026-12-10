package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface ListWorkCardFieldsTestSpec {
    var workspace: File
    fun configure(fields: List<Field>)
    fun list(): String

    data class Field(val name: String, val section: String, val pattern: String, val missing: String)

    @BeforeTest fun createWorkspace() {
        workspace = createTempDirectory("work-card-fields").toFile()
    }

    @AfterTest fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    fun writeCard(path: String, content: String) {
        workspace.resolve(path).apply { parentFile.mkdirs() }.writeText(content)
    }

    @Test
    fun fieldReportsCaptureFromLastMatchingLineInItsSection() = setup(object {
        val estimate = Field("estimate", "Time", "Estimate: (\\d+ \\w+)", "No estimate")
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
        val estimate = Field("estimate", "Time", "Estimate: (\\d+ \\w+)", "No estimate recorded")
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
        val estimate = Field("estimate", "Time", "\\d+ hours", "No estimate")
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
        val owner = Field("owner", "People", "Owner: (.+)", "none")
        val estimate = Field("estimate", "Time", "(?i)estimate: (.+)", "none")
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
}
