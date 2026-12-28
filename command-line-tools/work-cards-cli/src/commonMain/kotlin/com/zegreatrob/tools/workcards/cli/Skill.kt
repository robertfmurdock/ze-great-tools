package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.optionalValue
import com.zegreatrob.tools.workcards.WorkspaceFile
import com.zegreatrob.tools.workcards.installWorkCardsSkill
import com.zegreatrob.tools.workcards.workCardsSkill

class Skill : WorkCardsCommand("skill") {
    override fun help(context: Context) = "Print or install a SKILL.md for agents using the work-cards CLI."

    init {
        context { valueSources(SettingsFileSource { WorkspaceFile(".") }) }
    }

    private val format by formatOption()
    private val install by option(
        help = "Install in the agents (default) or claude skill directory, or a project-relative directory.",
    ).optionalValue("agents")

    private val force by option(help = "Replace differing skill content when installing.").flag()

    override fun run() {
        reportWarnings()
        val target = install ?: return echoMarkdown(cliSkill(), format)
        try {
            echo(installWorkCardsSkill(WorkspaceFile("."), cliSkill() + "\n", target, force))
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
    }

    private fun cliSkill() = workCardsSkill(
        explain = "work-cards explain ART-7",
        section = "work-cards explain ART-7 --section Goal",
        references = "work-cards references ART-7",
        list = "work-cards list",
        archived = "work-cards list --status archived",
        recent = "work-cards list --status archived --sort entered --limit=2",
        filter = "work-cards list --filter-field size --filter-value S",
        check = "work-cards check --json",
        checkScope = "Inspect `rules` in `.work-cards`. For a one-time [report](https://github.com/robertfmurdock/ze-great-tools/blob/main/command-line-tools/work-cards-cli/README.md#check-for-missing-fields), pass `--field` and `--rule` with `onMissing` set to `report`. Each replaces its configured array.",
        next = "work-cards next --prefix ART",
        example = "work-cards example",
    )
}
