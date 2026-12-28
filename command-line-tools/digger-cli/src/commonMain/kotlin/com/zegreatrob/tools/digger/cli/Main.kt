package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import com.zegreatrob.tools.cli.platformArgCorrection

fun main(args: Array<String>) = cli()
    .main(platformArgCorrection(args))

fun cli() = cli(injectedWarnings = emptyList())

/** [injectedWarnings] enter the reports' warning channel, so tests can exercise escalation without relying on any real warning. */
internal fun cli(injectedWarnings: List<String>) = Digger()
    .subcommands(
        CurrentContributionData(injectedWarnings),
        AllContributionData(injectedWarnings),
        Release(injectedWarnings),
        GenerateSettingsFile(),
        Guide(),
        Skill(),
    )
