package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands

fun main(args: Array<String>) = WorkCards()
    .subcommands(Example(), Explain(), ListWorkCards(), NextWorkCard(), References())
    .main(commandArguments(args))
