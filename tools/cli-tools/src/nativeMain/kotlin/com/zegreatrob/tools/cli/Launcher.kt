@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class, kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zegreatrob.tools.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.mordant.terminal.PrintRequest
import com.github.ajalt.mordant.terminal.Terminal
import com.github.ajalt.mordant.terminal.TerminalInterface
import com.zegreatrob.tools.adapter.git.GitException
import platform.posix.fputs
import platform.posix.stderr
import kotlin.system.exitProcess

fun CliktCommand.runNative(args: Array<String>) {
    try {
        context {
            terminal = Terminal(terminalInterface = LiteralErrors(terminal.terminalInterface))
        }.main(args)
    } catch (error: GitException) {
        fputs(error.toUserMessage(), stderr)
        exitProcess(1)
    }
}

// Mordant 3.1.1 passes stderr to fprintf as a format string, including Git's %n.
private class LiteralErrors(private val delegate: TerminalInterface) : TerminalInterface by delegate {
    override fun completePrintRequest(request: PrintRequest) {
        if (!request.stderr) return delegate.completePrintRequest(request)
        fputs(request.text, stderr)
        if (request.trailingLinebreak) fputs("\n", stderr)
    }
}
