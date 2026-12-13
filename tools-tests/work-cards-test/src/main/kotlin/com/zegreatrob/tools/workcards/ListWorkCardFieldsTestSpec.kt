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
    fun listFiltered(field: String, value: String): String
    fun filterFailure(field: String, value: String): String

    data class Field(
        val name: String,
        val missing: String?,
        val section: String? = null,
        val pattern: String? = null,
        val frontmatterKey: String? = null,
    )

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
    fun missingDisplayTextIdentifiesTheFieldAndHowToCompleteIt() = setup(object {
        val owner = Field("owner", null, frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-card.md", "# One")
    } exercise {
        filterFailure("owner", "team")
    } verify { message ->
        message.contains("Set 'missing' for field 'owner' to a fallback such as 'Unassigned'.")
            .assertIsEqualTo(true, message)
    }

    @Test
    fun filterUsesExactExtractedValueAndExcludesMissing() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-present.md", "---\nowner: none\n---\n# Present")
        writeCard("agents.d/work/CPL-2-missing.md", "# Missing")
        writeCard("agents.d/work/CPL-3-case.md", "---\nowner: None\n---\n# Different case")
    } exercise {
        listFiltered("owner", "none")
    } verify { report ->
        report.assertIsEqualTo("**Active work cards (1)**\n\n- Present · none · [`agents.d/work/CPL-1-present.md`](agents.d/work/CPL-1-present.md)")
    }

    @Test
    fun filterWithoutMatchesReturnsEmptyReport() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-card.md", "---\nowner: team\n---\n# One")
    } exercise {
        listFiltered("owner", "other")
    } verify { report ->
        report.assertIsEqualTo("**Active work cards (0)**\n\nNo work cards found.")
    }

    @Test
    fun unknownFilterFieldFails() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner))
        writeCard("agents.d/work/CPL-1-card.md", "# One")
    } exercise {
        filterFailure("missing", "team")
    } verify { message ->
        message.contains("Unknown work card field 'missing'.").assertIsEqualTo(true, message)
    }

    @Test
    fun duplicateConfiguredNamesFail() = setup(object {
        val owner = Field("owner", "none", frontmatterKey = "owner")
    }) {
        configure(listOf(owner, owner))
        writeCard("agents.d/work/CPL-1-card.md", "# One")
    } exercise {
        filterFailure("owner", "team")
    } verify { message ->
        message.contains("Duplicate work card field names.").assertIsEqualTo(true, message)
    }

    @Test
    fun fieldReportsCaptureFromLastMatchingLineInItsSection() = setup(object {
        val estimate = Field("estimate", "No estimate", section = "Time", pattern = "Estimate: (\\d+ \\w+)")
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
        val estimate = Field("estimate", "No estimate recorded", section = "Time", pattern = "Estimate: (\\d+ \\w+)")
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
        val estimate = Field("estimate", "No estimate", section = "Time", pattern = "\\d+ hours")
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
        val owner = Field("owner", "none", section = "People", pattern = "Owner: (.+)")
        val estimate = Field("estimate", "none", section = "Time", pattern = "(?i)estimate: (.+)")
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

    @Test
    fun frontmatterKeyReportsTopLevelValueFromLeadingBlock() = setup(object {
        val estimate = Field("estimate", "No estimate", frontmatterKey = "estimate")
        val issue = Field("issue", "No issue", frontmatterKey = "issue")
    }) {
        configure(listOf(estimate, issue))
        writeCard(
            "agents.d/work/CPL-6-card.md",
            """
            |---
            |plan:
            |  estimate: 9 weeks
            |estimate: 2 hours
            |issue: "#12"
            |---
            |# Six
            |estimate: 4 weeks
            """.trimMargin(),
        )
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (1)**
                |
                |- Six · 2 hours · #12 · [`agents.d/work/CPL-6-card.md`](agents.d/work/CPL-6-card.md)
            """.trimMargin(),
        )
    }

    @Test
    fun frontmatterKeyOutsideLeadingBlockShowsMissingText() = setup(object {
        val estimate = Field("estimate", "No estimate", frontmatterKey = "estimate")
    }) {
        configure(listOf(estimate))
        writeCard("agents.d/work/CPL-1-body.md", "# One\nestimate: 2 hours")
        writeCard("agents.d/work/CPL-2-rule.md", "# Two\n---\nestimate: 1 day\n---")
        writeCard("agents.d/work/CPL-3-other-keys.md", "---\nowner: team\nestimate:\n---\n# Three")
    } exercise {
        list()
    } verify { report ->
        report.assertIsEqualTo(
            """**Active work cards (3)**
                |
                |- One · No estimate · [`agents.d/work/CPL-1-body.md`](agents.d/work/CPL-1-body.md)
                |- Two · No estimate · [`agents.d/work/CPL-2-rule.md`](agents.d/work/CPL-2-rule.md)
                |- Three · No estimate · [`agents.d/work/CPL-3-other-keys.md`](agents.d/work/CPL-3-other-keys.md)
            """.trimMargin(),
        )
    }
}
