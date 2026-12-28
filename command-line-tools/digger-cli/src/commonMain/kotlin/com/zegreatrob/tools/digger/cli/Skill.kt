package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.zegreatrob.tools.digger.guide.diggerSkill

internal class Skill : CliktCommand() {
    override fun help(context: Context) = "Print a SKILL.md for agents using the installed Digger CLI."

    override fun run() = echo(diggerSkill(gradle = false))
}
