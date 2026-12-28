@file:OptIn(ExperimentalTime::class, ExperimentalVersionOverloading::class)

package com.zegreatrob.tools.digger.model

import kotlin.time.ExperimentalTime
import kotlin.time.Instant

data class Contribution(
    val lastCommit: String,
    val firstCommit: String,
    val authors: List<String>,
    val commitCount: Int,
    val dateTime: Instant?,
    val firstCommitDateTime: Instant?,
    val ease: Int?,
    val storyIds: List<String>,
    val semver: String?,
    val label: String?,
    val tagName: String?,
    val tagDateTime: Instant?,
    @IntroducedAt("5.30.0") val previousTagName: String? = null,
    @IntroducedAt("5.30.0") val previousTagCommit: String? = null,
    @IntroducedAt("5.30.0") val commitIds: List<String>? = null,
) {
    @Deprecated(
        "A contribution can carry several story IDs. Use storyIds instead. May be removed in next major version",
        ReplaceWith("storyIds.ifEmpty { null }?.joinToString(\", \")"),
    )
    val storyId: String? get() = storyIds.ifEmpty { null }?.joinToString(", ")
}
