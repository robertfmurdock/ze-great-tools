package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec.ExampleResult
import org.gradle.testkit.runner.TaskOutcome
import java.io.File

class WorkCardExampleFunctionalTest : WorkCardExampleTestSpec {
    override lateinit var workspace: File

    override fun configure(exampleFile: String?) {
        workspace.resolve("settings.gradle.kts").writeText("")
        workspace.resolve("build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.work-cards") }
            ${exampleFile?.let { "workCards { exampleFile.set(\"$it\") }" }.orEmpty()}
            """.trimIndent(),
        )
    }

    override fun example(): ExampleResult {
        val result = workCardsRunner(workspace, "showWorkCardExample", "-q").run()
        return when (result.task(":showWorkCardExample")?.outcome) {
            TaskOutcome.SUCCESS -> ExampleResult(text = result.output.removeSuffix("\n"))
            else -> ExampleResult(error = result.output)
        }
    }
}
