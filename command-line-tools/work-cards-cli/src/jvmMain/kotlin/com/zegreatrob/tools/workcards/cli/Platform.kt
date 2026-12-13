package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.parameters.options.RawOption
import com.github.ajalt.clikt.parameters.types.file

internal fun RawOption.workspaceDirectory() = file(mustExist = true, canBeFile = false)

internal fun commandArguments(args: Array<String>) = args
