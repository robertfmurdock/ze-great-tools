@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.parameters.options.RawOption
import com.github.ajalt.clikt.parameters.options.convert
import com.zegreatrob.tools.workcards.WorkspaceFile
import com.zegreatrob.tools.workcards.isDirectory
import com.zegreatrob.tools.workcards.isFile

internal actual fun RawOption.workspaceDirectory() = convert("PATH") { path ->
    val directory = WorkspaceFile(path)
    if (directory.isFile) fail("directory \"$path\" is a file.")
    if (!directory.isDirectory) fail("directory \"$path\" does not exist.")
    directory
}
