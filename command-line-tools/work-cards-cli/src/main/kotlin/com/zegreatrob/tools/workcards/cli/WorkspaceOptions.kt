package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.file
import com.zegreatrob.tools.workcards.WorkCardLayout.Companion.DEFAULT_ACTIVE_DIRECTORY
import com.zegreatrob.tools.workcards.WorkCardLayout.Companion.DEFAULT_ARCHIVED_DIRECTORY
import java.io.File

internal fun CliktCommand.workspaceOption() = option(
    "--workspace",
    help = "Workspace root and location of $SETTINGS_FILE (default: current directory)",
).file(mustExist = true, canBeFile = false).default(File("."))

internal fun CliktCommand.activeDirectoryOption() = option(
    "--active-directory",
    help = "Workspace-relative directory of active cards (default: $DEFAULT_ACTIVE_DIRECTORY)",
).default(DEFAULT_ACTIVE_DIRECTORY)

internal fun CliktCommand.archivedDirectoryOption() = option(
    "--archived-directory",
    help = "Workspace-relative directory of archived cards (default: $DEFAULT_ARCHIVED_DIRECTORY)",
).default(DEFAULT_ARCHIVED_DIRECTORY)
