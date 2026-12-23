package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.TaskOutcome
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

// Adds a synthetic warning to every Work Cards task at configuration time, so these tests outlive any particular production warning.
class WarningsAsErrorsFunctionalTest {
    private lateinit var workspace: TestWorkspace

    private val taskArguments = mapOf(
        "explainWorkCard" to listOf("--card=TOOL-1"),
        "findWorkCardReferences" to listOf("--card=TOOL-1"),
        "installWorkCardsSkill" to emptyList(),
        "listWorkCards" to emptyList(),
        "nextWorkCardId" to listOf("--prefix=TOOL"),
        "showWorkCardExample" to emptyList(),
        "showWorkCardsSkill" to emptyList(),
    )

    @BeforeTest fun createWorkspace() {
        workspace = TestWorkspace()
        workspace.resolve("settings.gradle.kts").writeText("")
        workspace.resolve("agents.d/work/TOOL-1-card.md").writeText("# Card")
        workspace.resolve("agents.d/work_completed/TOOL-2-old.md").writeText("# Old")
        workspace.resolve("example.md").writeText("# Example")
    }

    @AfterTest fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    private fun writeBuild(warningsAsErrors: String?) = workspace.resolve("build.gradle.kts").writeText(
        listOfNotNull(
            "@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)",
            "plugins { id(\"com.zegreatrob.tools.work-cards\") }",
            "workCards {",
            "    exampleFile.set(\"example.md\")",
            warningsAsErrors?.let { "    warningsAsErrors.set($it)" },
            "}",
            "tasks.withType<com.zegreatrob.tools.workcards.WorkCardsTask>().configureEach {",
            "    configurationWarnings.add(\"Synthetic warning from \$name\")",
            "}",
        ).joinToString("\n"),
    )

    private fun runAllTasks(): BuildResult = workCardsRunner(
        workspace,
        "--continue",
        "--configuration-cache",
        *taskArguments.flatMap { (task, arguments) -> listOf(task) + arguments }.toTypedArray(),
    ).run()

    private fun BuildResult.outcomes() = taskArguments.keys.associateWith { task(":$it")?.outcome }

    @Test
    fun warningsPrintAndEveryTaskSucceedsByDefault() = setup(object {}) {
        writeBuild(warningsAsErrors = null)
    } exercise {
        runAllTasks()
    } verify { result ->
        result.outcomes().assertIsEqualTo(taskArguments.mapValues { TaskOutcome.SUCCESS }, result.output)
        taskArguments.keys.filterNot { result.output.contains("WARNING: Synthetic warning from $it") }
            .assertIsEqualTo(emptyList(), result.output)
    }

    @Test
    fun warningsFailEveryTaskWhenWarningsAreErrors() = setup(object {}) {
        writeBuild(warningsAsErrors = "true")
    } exercise {
        runAllTasks()
    } verify { result ->
        result.outcomes().assertIsEqualTo(taskArguments.mapValues { TaskOutcome.FAILED }, result.output)
        taskArguments.keys.filterNot {
            result.output.contains("Warnings escalated to errors because warningsAsErrors is enabled: Synthetic warning from $it")
        }.assertIsEqualTo(emptyList(), result.output)
        result.output.contains("Active work cards").assertIsEqualTo(false, result.output)
        java.io.File(workspace.resolve(".agents/skills/work-cards/SKILL.md").path).exists().assertIsEqualTo(false)
    }
}
