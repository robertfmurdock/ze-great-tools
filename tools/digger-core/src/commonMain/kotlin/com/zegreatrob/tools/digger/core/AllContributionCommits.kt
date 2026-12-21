package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.ReleaseTag

internal fun GitAdapter.allContributionCommits(
    tagRefs: List<ReleaseTag>,
    fullLog: List<CommitRef>,
): List<Pair<ReleaseTag?, List<CommitRef>>> {
    if (fullLog.isEmpty()) return emptyList()
    val commits = if (tagRefs.isEmpty()) emptyMap() else fullLog.associateBy(CommitRef::id)
    val tags = tagRefs.inHistory(fullLog.asSequence().map(CommitRef::id)).toList()
    if (tags.isEmpty()) return listOf(null to fullLog.alwaysLeftParent())

    val untaggedHead: ReleaseTag? = null
    val beginningOfHistory: ReleaseTag? = null
    val boundaries = listOf(untaggedHead) + tags + beginningOfHistory
    return boundaries.zipWithNext { tag, previous ->
        val includedId = tag?.commitId ?: fullLog.first().id
        val excludedId = previous?.commitId
        tag to (commits.linearRange(includedId, excludedId) ?: gitRange(includedId, excludedId))
    }.filter { it.second.isNotEmpty() }
}

private fun GitAdapter.gitRange(includedId: String, excludedId: String?) = if (excludedId == null) {
    logWithRange(includedId)
} else {
    logWithRange("^$excludedId", includedId)
}

// Only a single-parent path proves both membership and order. Let Git order merges.
private fun Map<String, CommitRef>.linearRange(
    includedId: String,
    excludedId: String?,
): List<CommitRef>? = buildList {
    var id: String? = includedId
    while (id != excludedId) {
        val commit = this@linearRange[id] ?: return null
        if (commit.parents.size > 1) return null
        add(commit)
        id = commit.parents.singleOrNull()
    }
}
