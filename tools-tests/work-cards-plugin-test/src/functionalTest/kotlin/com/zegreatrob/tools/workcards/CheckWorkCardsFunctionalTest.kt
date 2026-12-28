package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.CheckWorkCardsTestSpec.Rule
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import org.gradle.testkit.runner.TaskOutcome
import java.io.StringWriter
import kotlin.test.Test

class CheckWorkCardsFunctionalTest : CheckWorkCardsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun checkCards(fields: List<Field>, rules: List<Rule>): String {
        configure(fields, rules, strict = true)
        return workCardsRunner(workspace, "checkWorkCards", "--json", "-q").build().output.trimEnd()
    }

    private fun configure(fields: List<Field>, rules: List<Rule>, strict: Boolean) {
        workspace.resolve("settings.gradle.kts").writeText("")
        workspace.resolve("build.gradle.kts").writeText(
            fieldsBuildScript(fields) + "\nworkCards {\n    warningsAsErrors.set($strict)\n" +
                rules.joinToString("\n") { it.declaration() } + "\n}",
        )
    }

    private fun Rule.declaration() = """
        checkField(${field.kotlinString()}) {
            onMissing.set(${onMissing.kotlinString()})
            status.set(${status.kotlinString()})
            reason.set(${reason.kotlinString()})
            ${fromId?.let { "fromId.set(${it.kotlinString()})" }.orEmpty()}
        }
    """.trimIndent()

    private data class CheckRun(val outcome: TaskOutcome?, val stdout: String, val stderr: String)

    @Test
    fun quietWarningsEscalateOnlyInStrictModeAndLeaveTheSameJsonReport() = setup(object {
        val field = Field("owner", "?", frontmatterKey = "owner")
        val rule = Rule("owner", "warn", "active", "Name the owner.")
        val message = "ART-1 — owner missing. Name the owner. (agents.d/work/ART-1-a.md)"
        fun check(strict: Boolean): CheckRun {
            configure(listOf(field), listOf(rule), strict)
            val stdout = StringWriter()
            val stderr = StringWriter()
            val result = workCardsRunner(workspace, "checkWorkCards", "--json", "-q")
                .forwardStdOutput(stdout).forwardStdError(stderr).run()
            return CheckRun(result.task(":checkWorkCards")?.outcome, "$stdout", "$stderr")
        }
    }) {
        workspace.resolve("agents.d/work/ART-1-a.md").writeText("# ART-1")
    } exercise {
        check(strict = false) to check(strict = true)
    } verify { (lenient, strict) ->
        lenient.outcome.assertIsEqualTo(TaskOutcome.SUCCESS, lenient.stderr)
        strict.outcome.assertIsEqualTo(TaskOutcome.FAILED, strict.stderr)
        listOf(lenient, strict).forEach { result ->
            result.stdout.trimEnd().assertIsEqualTo(
                """[{"id":"ART-1","path":"agents.d/work/ART-1-a.md","field":"owner","reason":"Name the owner.","response":"warn"}]""",
            )
            result.stderr.lines().count { it == "WARNING: $message" }.assertIsEqualTo(1, result.stderr)
        }
        strict.stderr.contains("Warnings escalated to errors because warningsAsErrors is enabled: $message")
            .assertIsEqualTo(true, strict.stderr)
    }

    @Test
    fun failingRuleStillReportsLaterWarningsAndInformationWithoutStrictMode() = setup(object {
        val rules = listOf(
            Rule("owner", "fail", "active", "Name the owner."),
            Rule("review", "warn", "active", "Request review."),
            Rule("size", "report", "active", "Estimate size."),
        )
    }) {
        workspace.resolve("agents.d/work/ART-1-a.md").writeText("# ART-1")
        configure(rules.map { Field(it.field, "?", frontmatterKey = it.field) }, rules, strict = false)
    } exercise {
        workCardsRunner(workspace, "checkWorkCards", "-q").buildAndFail()
    } verify { result ->
        result.output.lines().filter { "ART-1 — " in it }.sorted().assertIsEqualTo(
            listOf(
                "ART-1 — owner missing. Name the owner. (agents.d/work/ART-1-a.md)",
                "WARNING: ART-1 — review missing. Request review. (agents.d/work/ART-1-a.md)",
                "ART-1 — size missing. Estimate size. (agents.d/work/ART-1-a.md)",
            ).sorted(),
            result.output,
        )
        result.output.contains("Work card checks failed.").assertIsEqualTo(true, result.output)
    }

    @Test
    fun invalidStatusNamesTheFieldBeforeReadingTheWorkspace() = setup(object {
        val field = Field("size", "?", frontmatterKey = "size")
        val rule = Rule("size", "report", "started", "Estimate the size.")
    }) {
        configure(listOf(field), listOf(rule), strict = false)
    } exercise {
        workCardsRunner(workspace, "checkWorkCards", "-q").buildAndFail()
    } verify { result ->
        result.output.contains("Unknown status 'started' for 'size'.").assertIsEqualTo(true, result.output)
    }

    @Test
    fun changingTheFieldThenRemovingTheLastRuleUpdatesAnExistingLifecycle() = setup(object {
        val cards = workspace.resolve("backlog")
        val required = "checkField('owner') { onMissing.set('fail'); status.set('active'); reason.set('Name the owner.') }"
        fun check(fieldKey: String, rule: String) = workspace.resolve("build.gradle").run {
            writeText(
                """
                plugins {
                    id 'base'
                    id 'com.zegreatrob.tools.work-cards'
                }
                workCards {
                    activeDirectory.set('backlog')
                    field('owner') { frontmatterKey.set('$fieldKey'); missing.set('?') }
                    $rule
                }
                """.trimIndent(),
            )
            // Re-read edits between builds even when file watcher events arrive late.
            workCardsRunner(workspace, "check", "--configuration-cache", "--no-watch-fs").run()
        }
    }) {
        workspace.resolve("settings.gradle").writeText("")
        cards.resolve("ART-1-a.md").writeText("---\nassignee: Sam\n---")
    } exercise {
        val missing = check("owner", required)
        val found = check("assignee", required)
        cards.deleteRecursively()
        Triple(missing, found, check("owner", ""))
    } verify { (missing, found, disabled) ->
        missing.output.contains("ART-1 — owner missing. Name the owner. (backlog/ART-1-a.md)").assertIsEqualTo(true, missing.output)
        missing.task(":checkWorkCards")?.outcome.assertIsEqualTo(TaskOutcome.FAILED, missing.output)
        found.task(":checkWorkCards")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS, found.output)
        disabled.tasks.map { it.path }.assertIsEqualTo(listOf(":check"), disabled.output)
    }

    @Test
    fun lifecycleCheckSeesCorrectedEstimateWithCachedConfiguration() = setup(object {
        val card = workspace.resolve("agents.d/work/CPL-5-card.md")
        fun check() = workCardsRunner(workspace, "check", "--configuration-cache").build()
    }) {
        workspace.resolve("settings.gradle").writeText("")
        workspace.resolve("build.gradle").writeText(
            """
            plugins {
                id 'com.zegreatrob.tools.work-cards'
                id 'base'
            }
            workCards {
                warningsAsErrors.set(true)
                field('estimate') { frontmatterKey.set('estimate'); missing.set('Unestimated') }
                checkField('estimate') {
                    onMissing.set('report')
                    status.set('active')
                    reason.set('Estimate before starting.')
                }
            }
            """.trimIndent(),
        )
        card.writeText("# CPL-5")
    } exercise {
        val missing = check()
        card.writeText("---\nestimate: 2 days\n---\n# CPL-5")
        missing to check()
    } verify { (missing, fixed) ->
        listOf(missing, fixed).forEach { result ->
            result.task(":checkWorkCards")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS, result.output)
        }
        missing.output.contains("CPL-5 — estimate missing. Estimate before starting. (agents.d/work/CPL-5-card.md)").assertIsEqualTo(true, missing.output)
        fixed.output.contains("Configuration cache entry reused.").assertIsEqualTo(true, fixed.output)
        fixed.output.contains("estimate missing").assertIsEqualTo(false, fixed.output)
    }

    @Test
    fun standaloneCheckWithoutRulesReportsNoFindingsEvenWithoutCardDirectories() = setup(object {}) {
        workspace.resolve("settings.gradle.kts").writeText("")
        workspace.resolve("build.gradle.kts").writeText("""plugins { id("com.zegreatrob.tools.work-cards") }""")
    } exercise {
        workCardsRunner(workspace, "checkWorkCards", "--json", "-q").build()
    } verify { result ->
        result.output.trim().assertIsEqualTo("[]")
    }
}
