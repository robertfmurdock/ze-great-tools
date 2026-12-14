package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.zegreatrob.tools.workcards.workCardsSkill

class Skill : CliktCommand(name = "skill") {
    override fun help(context: Context) = "Print a SKILL.md for agents using the work-cards CLI."

    override fun run() = echo(
        workCardsSkill(
            explain = "work-cards explain ART-7",
            section = "work-cards explain ART-7 --section Goal",
            references = "work-cards references ART-7",
            list = "work-cards list",
            archived = "work-cards list --status archived",
            filter = "work-cards list --filter-field size --filter-value S",
            next = "work-cards next --prefix ART",
            example = "work-cards example",
        ),
    )
}
