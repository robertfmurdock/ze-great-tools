package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.zegreatrob.tools.tagger.guide.taggerSkill

internal class Skill : CliktCommand() {
    override fun help(context: Context) = "Print a SKILL.md for agents using the installed Tagger CLI."

    override fun run() = echo(taggerSkill(gradle = false))
}
