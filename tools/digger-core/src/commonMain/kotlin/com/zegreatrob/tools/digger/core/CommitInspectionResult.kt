@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.digger.core

internal data class CommitInspectionResult(
    val storyIds: List<String>,
    val ease: Int?,
    val authors: List<String>,
    val semver: SemverType?,
)
