@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec.ExampleResult

class WorkCardExampleCoreTest : WorkCardExampleTestSpec {
    override lateinit var workspace: TestWorkspace
    private var exampleFile: String? = null

    override fun configure(exampleFile: String?) {
        this.exampleFile = exampleFile
    }

    override fun example() = try {
        ExampleResult(text = workCardExample(WorkspaceFile(workspace.path), exampleFile))
    } catch (failure: IllegalArgumentException) {
        ExampleResult(error = failure.message.orEmpty())
    }
}
