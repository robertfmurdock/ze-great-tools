package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
data class WorkCard(
    val id: String,
    val status: WorkCardStatus,
    val path: String,
    val lines: List<String>,
    val references: List<WorkCardReference>,
)

@InternalToolsApi
enum class WorkCardStatus(val label: String) {
    ACTIVE("active"),
    ARCHIVED("archived"),
}

/** A link from card [line] (1-based) to a workspace-relative [target], including any `#anchor`. */
@InternalToolsApi
data class WorkCardReference(val line: Int, val target: String)
