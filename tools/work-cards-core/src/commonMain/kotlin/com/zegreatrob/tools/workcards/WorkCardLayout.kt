package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

/** Where a workspace keeps its work cards. Directories are workspace-relative. */
@InternalToolsApi
data class WorkCardLayout(
    val workspace: WorkspaceFile,
    val activeDirectory: String,
    val archivedDirectory: String,
) {
    companion object {
        const val DEFAULT_ACTIVE_DIRECTORY = "agents.d/work"
        const val DEFAULT_ARCHIVED_DIRECTORY = "agents.d/work_completed"
    }
}
