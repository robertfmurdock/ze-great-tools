package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.NoOpCliktCommand
import com.github.ajalt.clikt.parameters.options.versionOption

class WorkCards : NoOpCliktCommand(name = "work-cards") {
    init {
        versionOption(WORK_CARDS_VERSION)
    }

    override fun help(context: Context) = """
        Read Markdown work cards. For one section, use your card ID, heading and workspace path:

        work-cards explain ART-7 --section Goal --workspace /path/to/project
    """.trimIndent()
}
