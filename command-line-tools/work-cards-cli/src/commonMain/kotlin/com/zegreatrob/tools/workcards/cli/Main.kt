package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import com.zegreatrob.tools.cli.platformArgCorrection

fun main(args: Array<String>) = WorkCards()
    .subcommands(Example(), Explain(), ListWorkCards(), NextWorkCard(), References(), Skill())
    .main(platformArgCorrection(args))
