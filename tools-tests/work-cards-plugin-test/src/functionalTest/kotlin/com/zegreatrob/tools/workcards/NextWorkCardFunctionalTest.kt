package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import java.io.File

class NextWorkCardFunctionalTest : NextWorkCardTestSpec {
    override lateinit var workspace: File
    override fun configure() {
        workspace.resolve("settings.gradle.kts").writeText("")
        workspace.resolve("build.gradle.kts").writeText(workCardsBuildScript(WorkCardSettings("cards", "done")))
    }
    override fun suggest(prefix: String): Result<String> = runCatching {
        workCardsRunner(workspace, "nextWorkCardId", "--prefix=$prefix", "-q").build().output.trim()
    }
}
