package com.zegreatrob.tools.digger.core

data class MessageDigResult(
    val storyIds: List<String>,
    val ease: Int?,
    val coauthors: List<String>,
    val semver: SemverType?,
) {
    @Deprecated(
        "A message can carry several story IDs. Use storyIds instead. May be removed in next major version",
        ReplaceWith("storyIds.firstOrNull()"),
    )
    val storyId: String? get() = storyIds.firstOrNull()
}
