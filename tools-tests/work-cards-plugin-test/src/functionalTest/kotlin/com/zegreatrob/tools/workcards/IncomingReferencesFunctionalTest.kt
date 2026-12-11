package com.zegreatrob.tools.workcards

import java.io.File

class IncomingReferencesFunctionalTest : IncomingReferencesTestSpec {
    override lateinit var workspace: File
    override fun configure(active: String, archived: String) {
        writeFile("settings.gradle.kts", "")
        writeFile("build.gradle.kts", workCardsBuildScript(ExplainWorkCardTestSpec.WorkCardSettings(active, archived)))
    }
    override fun references(id: String): IncomingReferencesTestSpec.Outcome {
        val result = runCatching { workCardsRunner(workspace, "findWorkCardReferences", "--card=$id", "-q").build() }
        return result.fold(
            { IncomingReferencesTestSpec.Outcome.Report(it.output.trimEnd()) },
            { IncomingReferencesTestSpec.Outcome.Failure(it.message.orEmpty()) },
        )
    }
}
