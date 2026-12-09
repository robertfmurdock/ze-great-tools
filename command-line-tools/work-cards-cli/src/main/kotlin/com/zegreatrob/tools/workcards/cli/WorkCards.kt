package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.NoOpCliktCommand

class WorkCards : NoOpCliktCommand(name = "work-cards") {
    override fun help(context: Context) = "Read work cards kept as Markdown files in a workspace."
}
