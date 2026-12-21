package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi
import kotlin.time.Instant

@InternalToolsApi
data class ReleaseTag(
    val ref: TagObject,
    val commitId: String,
    val dateTime: Instant?,
)

@InternalToolsApi
data class TagObject(val name: String, val id: String, val annotated: Boolean)
