package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.mordant.markdown.Markdown

internal fun CliktCommand.formatOption() = option(
    "--format",
    help = "Auto (default) renders Markdown on a terminal and preserves source when piped. Set format in .work-cards.",
).choice("auto", "rendered", "markdown").default("auto")

internal fun CliktCommand.echoMarkdown(source: String, format: String) = echo(markdownRenderer(format)?.invoke(source) ?: source)

internal fun CliktCommand.markdownRenderer(format: String): ((String) -> String)? {
    val render = format == "rendered" || (format == "auto" && terminal.terminalInfo.outputInteractive)
    if (!render) return null
    return { source -> terminal.render(Markdown(source)) }
}
