package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import com.zegreatrob.tools.cli.platformArgCorrection

fun main(args: Array<String>) = cli()
    .main(platformArgCorrection(args))

fun cli() = cli(Tag())

internal fun cli(tag: Tag = Tag(), calculateVersion: CalculateVersion = CalculateVersion()) = Tagger()
    .subcommands(calculateVersion)
    .subcommands(tag)
    .subcommands(Guide())
    .subcommands(Skill())
    .subcommands(GenerateSettingsFile())
