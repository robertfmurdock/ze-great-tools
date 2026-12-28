package com.zegreatrob.tools.digger.json

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.core.ReleaseQueryFailure
import com.zegreatrob.tools.digger.model.Contribution
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

@InternalToolsApi
fun DiggerCore.releaseJson(tag: String?, only: String?): String = when (only) {
    null, "summary" -> release(tag).toJsonString()
    "authors" -> release(tag).project("authors", Contribution::authors)
    "stories" -> release(tag).project("storyIds", Contribution::storyIds)
    else -> throw ReleaseQueryFailure("INVALID_PROJECTION", "Choose summary, authors or stories for --only or releaseOnly.")
}

private fun Contribution.project(field: String, values: (Contribution) -> List<String>) = buildJsonObject {
    tagName?.let { put("tagName", it) }
    put("lastCommit", lastCommit)
    previousTagName?.let { put("previousTagName", it) }
    previousTagCommit?.let { put("previousTagCommit", it) }
    putJsonArray(field) { values(this@project).forEach { add(it) } }
}.toString()
