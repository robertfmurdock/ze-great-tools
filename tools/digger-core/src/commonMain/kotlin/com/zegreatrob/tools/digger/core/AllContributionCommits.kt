package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.ReleaseTag

internal data class ContributionWindow(
    val tag: ReleaseTag?,
    val previous: ReleaseTag?,
    val commits: List<CommitRef>,
)

internal fun GitAdapter.allContributionCommits(
    tagRefs: List<ReleaseTag>,
    fullLog: List<CommitRef>,
): List<ContributionWindow> {
    if (fullLog.isEmpty()) return emptyList()
    val head = fullLog.first().id
    val releases = tagRefs.releaseBoundaries(head, fullLog.asSequence().map(CommitRef::id))
    val boundaries = listOf(releases.head) + releases.previous.toList()
    if (boundaries.all { it == null }) return listOf(ContributionWindow(null, null, fullLog.alwaysLeftParent()))

    val commits = fullLog.associateBy(CommitRef::id)
    val beginningOfHistory: ReleaseTag? = null
    return (boundaries + beginningOfHistory).zipWithNext { tag, previous ->
        val includedId = tag?.commitId ?: head
        val excludedId = previous?.commitId
        ContributionWindow(tag, previous, commits.linearRange(includedId, excludedId) ?: gitRange(includedId, excludedId))
    }.filter { it.commits.isNotEmpty() }
}

internal fun GitAdapter.gitRange(includedId: String, excludedId: String?) = if (excludedId == null) {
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
