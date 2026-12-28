package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.parameters.options.option
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.releaseJson

internal class Release(injectedWarnings: List<String>) :
    ContributionCommand(
        injectedWarnings,
        "help/release.md",
        "release.json",
        OutputFormat.JSON,
    ) {
    private val tag by option(help = "Exact release tag. Uses releaseTag when configured, otherwise the current contribution.")
    private val only by option(help = "Choose summary, authors or stories.")

    override fun report(core: DiggerCore, config: DiggerConfig) = core.releaseJson(tag ?: config.releaseTag, only ?: config.releaseOnly)
}
