package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import com.zegreatrob.tools.cli.platformArgCorrection

fun main(args: Array<String>) = cli().main(platformArgCorrection(args))

internal fun cli() = WorkCards()
    .subcommands(CheckWorkCards(), Example(), Explain(), ListWorkCards(), NextWorkCard(), References(), Skill())
