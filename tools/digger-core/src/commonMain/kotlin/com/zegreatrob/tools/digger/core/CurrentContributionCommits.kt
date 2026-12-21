package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.ReleaseTag

internal fun GitAdapter.currentContributionCommits(previousTag: ReleaseTag?): List<CommitRef> = if (previousTag == null) {
    log()
} else {
    logWithRange("^${previousTag.commitId}", "HEAD")
}
