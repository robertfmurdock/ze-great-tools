package com.zegreatrob.tools.workcards

import java.io.File

/** Where a workspace keeps its work cards. Directories are workspace-relative. */
data class WorkCardLayout(
    val workspace: File,
    val activeDirectory: String = DEFAULT_ACTIVE_DIRECTORY,
    val archivedDirectory: String = DEFAULT_ARCHIVED_DIRECTORY,
) {
    companion object {
        const val DEFAULT_ACTIVE_DIRECTORY = "agents.d/work"
        const val DEFAULT_ARCHIVED_DIRECTORY = "agents.d/work_completed"
    }
}
