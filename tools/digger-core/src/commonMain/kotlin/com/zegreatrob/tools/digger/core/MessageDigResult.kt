package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
data class MessageDigResult(
    val storyIds: List<String>,
    val ease: Int?,
    val coauthors: List<String>,
    val semver: SemverType?,
)
