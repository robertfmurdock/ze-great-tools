package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.WorkCardExampleTestSpec.ExampleResult
import java.io.File

class WorkCardExampleCoreTest : WorkCardExampleTestSpec {
    override lateinit var workspace: File
    private var exampleFile: String? = null

    override fun configure(exampleFile: String?) {
        this.exampleFile = exampleFile
    }

    override fun example() = try {
        ExampleResult(text = workCardExample(workspace, exampleFile))
    } catch (failure: IllegalArgumentException) {
        ExampleResult(error = failure.message.orEmpty())
    }
}
