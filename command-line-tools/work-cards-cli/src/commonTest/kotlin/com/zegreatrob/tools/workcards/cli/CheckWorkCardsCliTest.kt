package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.CheckWorkCardsTestSpec
import com.zegreatrob.tools.workcards.CheckWorkCardsTestSpec.Rule
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.writeText
import kotlin.test.Test

class CheckWorkCardsCliTest : CheckWorkCardsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun checkCards(fields: List<Field>, rules: List<Rule>): String = runPackagedCli(
        workspace,
        "check",
        "--json",
        "--warnings-as-errors=true",
        *fields.map { "--field=${it.toJson()}" }.toTypedArray(),
        *rules.map { "--rule=${it.toJson()}" }.toTypedArray(),
    ).successfulReport()

    @Test
    fun noRulesSkipsFieldValidationAndMissingCardDirectories() = setup(object {}) {
        workspace.writeSettingsFile("fields" to """[{"unknown":"invalid field"}]""")
    } exercise {
        workspace.runCheck("--json")
    } verify { run ->
        run.assertIsEqualTo(CliRun(0, "[]\n", ""))
    }

    @Test
    fun invalidRulesNameTheOffendingSettingBeforeReadingCards() = setup(object {
        val field = Field("size", "?", frontmatterKey = "size")
        val rule = Rule("size", "report", "active", "Estimate it.")
        val errors = mapOf(
            "{}" to "Expected a work card rule as JSON.",
            rule.copy(field = "owner").toJson() to "Unknown work card field 'owner'.",
            rule.copy(status = "open").toJson() to "Unknown status 'open'",
            rule.copy(onMissing = "ignore").toJson() to "Unknown onMissing 'ignore'",
            rule.toJson().dropLast(1) + """, "fromID":"ART-2"}""" to "Unknown rule setting 'fromID'",
        )
    }) exercise {
        errors.map { (json, message) ->
            cli().test(listOf("check", "--workspace=${workspace.path}", "--field=${field.toJson()}", "--rule=$json")) to message
        }
    } verify { results ->
        results.forEach { (run, message) ->
            run.statusCode.assertIsEqualTo(1, run.stderr)
            run.stdout.assertIsEqualTo("")
            run.stderr.contains(message).assertIsEqualTo(true, run.stderr)
        }
    }

    @Test
    fun fieldFlagsReplaceConfiguredFieldsWithoutReplacingRules() = setup(object {
        val rule = Rule("size", "fail", "active", "Estimate it.")
        val field = Field("size", "?", frontmatterKey = "size")
    }) {
        workspace.resolve("agents.d/work/ART-1-a.md").writeText("# Missing")
        workspace.writeSettingsFile("fields" to """[{"bad":"invalid"}]""", "rules" to "[${rule.toJson()}]")
    } exercise {
        workspace.runCheck("--field=${field.toJson()}")
    } verify { run ->
        run.exitCode.assertIsEqualTo(1, run.stderr)
        run.stdout.assertIsEqualTo("ART-1 — size missing. Estimate it. (agents.d/work/ART-1-a.md)\n")
    }

    @Test
    fun failingRulesLeaveTheCardAvailableToListAndExplain() = setup(object {
        val field = Field("size", "Unestimated", frontmatterKey = "size")
        val rule = Rule("size", "fail", "active", "Estimate it.")
        val location = "--workspace=${workspace.path}"
    }) {
        workspace.resolve("agents.d/work/ART-1-a.md").writeText("# Missing")
        workspace.writeSettingsFile("fields" to "[${field.toJson()}]", "rules" to "[${rule.toJson()}]", "json" to "true")
    } exercise {
        Triple(cli().test(listOf("check", location)), cli().test(listOf("list", location)), cli().test(listOf("explain", "ART-1", location)))
    } verify { (check, list, explain) ->
        check.statusCode.assertIsEqualTo(1, check.stderr)
        list.statusCode.assertIsEqualTo(0, list.stderr)
        list.stdout.contains("Missing · Unestimated").assertIsEqualTo(true, list.stdout)
        explain.statusCode.assertIsEqualTo(0, explain.stderr)
        explain.stdout.contains("1 | # Missing").assertIsEqualTo(true, explain.stdout)
    }

    @Test
    fun strictWarningsPreserveJsonAndTheFlagCanRelaxThem() = setup(object {
        val field = Field("size", "?", frontmatterKey = "size")
        val warning = Rule("size", "warn", "active", "Estimate it.")
        val message = "ART-1 — size missing. Estimate it. (cards/ART-1-a.md)"
    }) {
        workspace.resolve("cards/ART-1-a.md").writeText("# Missing")
        workspace.writeSettingsFile(
            "activeDirectory" to "\"cards\"",
            "fields" to "[${field.toJson()}]",
            "rules" to "[${warning.toJson()}]",
            "warningsAsErrors" to "true",
        )
    } exercise {
        runPackagedCli(workspace, "check", "--json") to workspace.runCheck("--warnings-as-errors=false")
    } verify { (strict, relaxed) ->
        strict.exitCode.assertIsEqualTo(1)
        strict.stdout.trimEnd().assertIsEqualTo("""[{"id":"ART-1","path":"cards/ART-1-a.md","field":"size","reason":"Estimate it.","response":"warn"}]""")
        strict.stderr.assertIsEqualTo("WARNING: $message\nWarnings escalated to errors because warningsAsErrors is enabled: $message\n")
        relaxed.assertIsEqualTo(CliRun(0, "", "WARNING: $message\n"))
    }

    @Test
    fun aFailedCheckReportsEveryFindingAndReplacesConfiguredRules() = setup(object {
        val owner = Field("owner", "?", frontmatterKey = "owner")
        val size = Field("size", "?", frontmatterKey = "size")
        val fail = Rule("owner", "fail", "active", "Assign it.")
        val report = Rule("size", "report", "all", "Estimate it.")
    }) {
        workspace.resolve("agents.d/work/ART-1-a.md").writeText("# Missing")
        workspace.resolve("agents.d/work_completed/ART-2-b.md").writeText("# Archived")
        workspace.writeSettingsFile(
            "fields" to "[${owner.toJson()},${size.toJson()}]",
            "rules" to "[${Rule("size", "warn", "active", "Ignored.").toJson()}]",
            "json" to "true",
        )
    } exercise {
        val options = arrayOf("--rule=${fail.toJson()}", "--rule=${report.toJson()}")
        workspace.runCheck(*options) to workspace.runCheck(*options, "--json=false")
    } verify { (json, plain) ->
        json.exitCode.assertIsEqualTo(1)
        json.stdout.trimEnd().assertIsEqualTo(
            """[{"id":"ART-1","path":"agents.d/work/ART-1-a.md","field":"owner","reason":"Assign it.","response":"fail"},""" +
                """{"id":"ART-1","path":"agents.d/work/ART-1-a.md","field":"size","reason":"Estimate it.","response":"report"},""" +
                """{"id":"ART-2","path":"agents.d/work_completed/ART-2-b.md","field":"size","reason":"Estimate it.","response":"report"}]""",
        )
        json.stderr.assertIsEqualTo("Work card checks failed.\n")
        plain.exitCode.assertIsEqualTo(1)
        plain.stdout.assertIsEqualTo(
            "ART-1 — owner missing. Assign it. (agents.d/work/ART-1-a.md)\n" +
                "ART-1 — size missing. Estimate it. (agents.d/work/ART-1-a.md)\n" +
                "ART-2 — size missing. Estimate it. (agents.d/work_completed/ART-2-b.md)\n",
        )
    }
}

class CheckWorkCardsSettingsFileCliTest : CheckWorkCardsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun checkCards(fields: List<Field>, rules: List<Rule>): String {
        workspace.writeSettingsFile(
            "fields" to fields.joinToString(",", "[", "]") { it.toJson() },
            "rules" to rules.joinToString(",", "[", "]") { it.toJson() },
            "json" to "true",
            "warningsAsErrors" to "true",
        )
        return workspace.runCheck().successfulReport()
    }
}

private fun Rule.toJson() = listOfNotNull(
    "field" to field,
    "onMissing" to onMissing,
    "status" to status,
    "reason" to reason,
    fromId?.let { "fromId" to it },
).joinToString(", ", "{", "}") { (key, value) -> "${key.jsonString()}: ${value.jsonString()}" }

private fun TestWorkspace.runCheck(vararg options: String): CliRun {
    val result = cli().test(listOf("check", "--workspace=$path", *options))
    return CliRun(result.statusCode, result.stdout, result.stderr)
}
