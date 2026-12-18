package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.NoOpCliktCommand
import com.github.ajalt.clikt.parameters.options.versionOption

class WorkCards : NoOpCliktCommand(name = "work-cards") {
    init {
        versionOption(WORK_CARDS_VERSION)
    }

    override fun help(context: Context) = "Read work cards kept as Markdown files in a workspace."
}
