package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.obj
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.TestWorkspace
import com.zegreatrob.tools.workcards.WorkspaceFile
import com.zegreatrob.tools.workcards.isFile
import com.zegreatrob.tools.workcards.writeText
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

// Seeds a synthetic warning so these tests outlive any particular production warning.
class WarningsAsErrorsCliTest {
    private lateinit var workspace: TestWorkspace

    @BeforeTest fun createWorkspace() {
        workspace = TestWorkspace()
        workspace.resolve("agents.d/work_completed").resolve("TOOL-1-card.md").writeText("# Card")
        workspace.resolve("agents.d/work").resolve("TOOL-2-card.md").writeText("# Linking\n[Card](../work_completed/TOOL-1-card.md)")
        workspace.resolve("example.md").writeText("# Example")
    }

    @AfterTest fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    private val workspaceOption get() = "--workspace=${workspace.path}"

    private fun runWithWarning(vararg arguments: String): CliktCommandTestResult = cli()
        .context { obj = Warnings().apply { add("Synthetic warning") } }
        .test(arguments.toList())

    @Test
    fun warningsPrintAndTheCommandSucceedsByDefault() = setup(object {}) exercise {
        runWithWarning("next", workspaceOption, "--prefix=TOOL")
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.stderr)
        result.stdout.assertIsEqualTo("TOOL-3\n")
        result.stderr.assertIsEqualTo("WARNING: Synthetic warning\n")
    }

    @Test
    fun warningsFailTheCommandWithoutItsResultWhenWarningsAreErrors() = setup(object {}) exercise {
        runWithWarning("next", workspaceOption, "--prefix=TOOL", "--warnings-as-errors=true")
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.stderr)
        result.stdout.assertIsEqualTo("")
        result.stderr.assertIsEqualTo("WARNING: Synthetic warning\n$ESCALATION\n")
    }

    @Test
    fun aWarningPreventsInstallingTheSkillOnlyWhenWarningsAreErrors() = setup(object {
        val target = "build/tmp/skill-${Random.nextLong().toULong()}"
        val skill = WorkspaceFile("$target/SKILL.md")
    }) exercise {
        listOf("true", "false").map { warningsAsErrors ->
            val result = runWithWarning("skill", "--install=$target", "--warnings-as-errors=$warningsAsErrors")
            result.statusCode to skill.isFile
        }
    } verify { (escalated, permitted) ->
        escalated.assertIsEqualTo(1 to false)
        permitted.assertIsEqualTo(0 to true)
    }

    @Test
    fun settingsFileEnablesWarningsAsErrorsAndAFlagOverridesIt() = setup(object {}) {
        workspace.writeSettingsFile("warningsAsErrors" to "true")
    } exercise {
        runWithWarning("next", workspaceOption, "--prefix=TOOL") to
            runWithWarning("next", workspaceOption, "--prefix=TOOL", "--warnings-as-errors=false")
    } verify { (configured, overridden) ->
        configured.statusCode.assertIsEqualTo(1, configured.stderr)
        overridden.statusCode.assertIsEqualTo(0, overridden.stderr)
    }

    @Test
    fun everyCommandPrintsWarningsAndFailsOnlyWhenWarningsAreErrors() = setup(object {
        val invocations = mapOf(
            "check" to listOf(workspaceOption),
            "example" to listOf(workspaceOption, "--example-file=example.md"),
            "explain" to listOf("TOOL-1", workspaceOption),
            "list" to listOf(workspaceOption),
            "next" to listOf(workspaceOption, "--prefix=TOOL"),
            "references" to listOf("TOOL-1", workspaceOption),
            "skill" to emptyList(),
        )
    }) exercise {
        invocations.mapValues { (command, arguments) ->
            runWithWarning(command, *arguments.toTypedArray()) to
                runWithWarning(command, *arguments.toTypedArray(), "--warnings-as-errors=true")
        }
    } verify { results ->
        results.keys.assertIsEqualTo(cli().registeredSubcommands().map { it.commandName }.toSet())
        results.mapValues { (_, runs) -> Triple(runs.first.statusCode, runs.second.statusCode, runs.second.stderr) }
            .assertIsEqualTo(invocations.mapValues { Triple(0, 1, "WARNING: Synthetic warning\n$ESCALATION\n") })
    }
}

private const val ESCALATION = "Warnings escalated to errors because warningsAsErrors is enabled: Synthetic warning"
