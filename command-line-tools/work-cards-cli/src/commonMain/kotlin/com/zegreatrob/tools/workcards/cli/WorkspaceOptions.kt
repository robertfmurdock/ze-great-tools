@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.OptionWithValues
import com.github.ajalt.clikt.parameters.options.RawOption
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.zegreatrob.tools.workcards.WorkCardLayout.Companion.DEFAULT_ACTIVE_DIRECTORY
import com.zegreatrob.tools.workcards.WorkCardLayout.Companion.DEFAULT_ARCHIVED_DIRECTORY
import com.zegreatrob.tools.workcards.WorkspaceFile

internal fun CliktCommand.workspaceOption() = option(
    "--workspace",
    help = "Workspace root and location of $SETTINGS_FILE (default: current directory)",
).workspaceDirectory().default(WorkspaceFile("."))

internal fun CliktCommand.activeDirectoryOption() = option(
    "--active-directory",
    help = "Workspace-relative directory of active cards (default: $DEFAULT_ACTIVE_DIRECTORY)",
).default(DEFAULT_ACTIVE_DIRECTORY)

internal fun CliktCommand.archivedDirectoryOption() = option(
    "--archived-directory",
    help = "Workspace-relative directory of archived cards (default: $DEFAULT_ARCHIVED_DIRECTORY)",
).default(DEFAULT_ARCHIVED_DIRECTORY)

internal expect fun RawOption.workspaceDirectory(): OptionWithValues<WorkspaceFile?, WorkspaceFile, WorkspaceFile>
