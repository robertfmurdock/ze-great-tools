package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.adapter.git.CommitRef

// Preserve Git log order even when a merge exposes a parent before its child.
internal fun List<CommitRef>.alwaysLeftParent(): List<CommitRef> = buildList {
    for (commit in this@alwaysLeftParent) {
        if (isEmpty() || commit.id == last().parents.firstOrNull()) add(commit)
    }
}
