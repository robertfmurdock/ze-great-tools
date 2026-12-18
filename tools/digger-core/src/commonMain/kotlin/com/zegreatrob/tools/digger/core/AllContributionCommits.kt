package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.TagRef

internal fun GitAdapter.allContributionCommits(
    tagRefs: List<TagRef>,
    fullLog: List<CommitRef>,
): List<Pair<TagRef?, List<CommitRef>>> {
    if (fullLog.isEmpty()) return emptyList()
    val commits = fullLog.associateBy(CommitRef::id)
    val tags = tagRefs.distinctBy { it.commitId }.filter { it.commitId in commits }
    if (tags.isEmpty()) return listOf(null to fullLog.alwaysLeftParent())

    return tags.tagPairs().map { (tag, previous) ->
        val start = tag?.commitId ?: fullLog.first().id
        val end = previous?.commitId
        tag to (commits.linearRange(start, end) ?: gitRange(start, end))
    }.filter { it.second.isNotEmpty() }
}

private fun GitAdapter.gitRange(start: String, end: String?) = if (end == null) {
    logWithRange(start)
} else {
    logWithRange("^$end", start)
}

// Only a single-parent path proves both membership and order. Let Git order merges.
private fun Map<String, CommitRef>.linearRange(start: String, end: String?): List<CommitRef>? = buildList {
    var id: String? = start
    while (id != end) {
        val commit = this@linearRange[id] ?: return null
        if (commit.parents.size > 1) return null
        add(commit)
        id = commit.parents.singleOrNull()
    }
}

private fun List<TagRef>.tagPairs(): List<Pair<TagRef?, TagRef?>> = listOf(Pair(null, firstOrNull())) + mapIndexed { index, commitRef ->
    commitRef to getOrNull(index + 1)
}
