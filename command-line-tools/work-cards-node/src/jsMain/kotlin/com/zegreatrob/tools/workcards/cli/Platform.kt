package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.parameters.options.RawOption
import com.github.ajalt.clikt.parameters.options.convert
import com.zegreatrob.tools.workcards.WorkspaceFile

@JsModule("node:process")
@JsNonModule
private external val process: dynamic

internal fun RawOption.workspaceDirectory() = convert("PATH") { path ->
    val directory = WorkspaceFile(path)
    if (directory.isFile) fail("directory \"$path\" is a file.")
    if (!directory.isDirectory) fail("directory \"$path\" does not exist.")
    directory
}

internal fun commandArguments(@Suppress("UNUSED_PARAMETER") args: Array<String>) = process.argv.slice(2).unsafeCast<Array<String>>()
