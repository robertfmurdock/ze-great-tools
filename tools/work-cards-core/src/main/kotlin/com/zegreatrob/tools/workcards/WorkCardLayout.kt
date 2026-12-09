package com.zegreatrob.tools.workcards

import java.io.File

/**
 * Where a workspace keeps its work cards and how their IDs are written. Directories are workspace-relative.
 * Each alias is another prefix accepted on input for the same canonical [idPrefix].
 */
data class WorkCardLayout(
    val workspace: File,
    val activeDirectory: String = DEFAULT_ACTIVE_DIRECTORY,
    val archivedDirectory: String = DEFAULT_ARCHIVED_DIRECTORY,
    val idPrefix: String = DEFAULT_ID_PREFIX,
    val idAliases: Set<String> = emptySet(),
) {
    companion object {
        const val DEFAULT_ACTIVE_DIRECTORY = "agents.d/work"
        const val DEFAULT_ARCHIVED_DIRECTORY = "agents.d/work_completed"
        const val DEFAULT_ID_PREFIX = "TOOL"
    }
}
