package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.ReleaseTag
import com.zegreatrob.tools.adapter.git.RepositoryDepth

@InternalToolsApi
class DiggerCore(
    private val label: String?,
    private val gitWrapper: GitAdapter,
    private val messageDigger: MessageDigger,
    private val warn: (String) -> Unit,
    private val tagRegex: Regex = Defaults.tagRegex,
    private val annotatedTagsOnly: Boolean = Defaults.ANNOTATED_TAGS_ONLY,
    private val requireFreshTags: Boolean? = null,
    private val tagRemote: String? = null,
) {
    private fun matchingTags(): List<ReleaseTag> {
        if (requireFreshTags == null) warn(FRESH_TAGS_DEFAULT_CHANGE)
        val verify = requireFreshTags ?: Defaults.REQUIRE_FRESH_TAGS
        return gitWrapper.matchingTags(tagRegex, annotatedTagsOnly, verify, tagRemote)
    }

    private fun warnIfShallow() {
        if (gitWrapper.repositoryDepth() == RepositoryDepth.SHALLOW) {
            warn("This checkout is shallow. Digger may omit stories and credits. Fetch full history and tags, then rerun Digger.")
        }
    }

    fun currentContributionData() = with(gitWrapper) {
        val tags = matchingTags()
        warnIfShallow()
        if (tags.isEmpty()) return@with contribution(null, log())
        val head = headCommitId()
        val boundaries = tags.releaseBoundaries(head, historyIds(head))
        contribution(boundaries.head, currentContributionCommits(boundaries.previous.firstOrNull()))
    }

    fun allContributionData() = with(gitWrapper) {
        val tags = matchingTags()
        warnIfShallow()
        allContributionCommits(tags, if (tags.isEmpty()) log() else releaseHistory()).map { (tag, commits) -> contribution(tag, commits) }
    }

    private fun contribution(tag: ReleaseTag?, commits: List<CommitRef>) = messageDigger.contribution(commits, warn).copy(
        label = label,
        tagName = tag?.ref?.name,
        tagDateTime = tag?.dateTime,
    )

    companion object {
        const val FRESH_TAGS_DEFAULT_CHANGE = "requireFreshTags is not set, so Digger reports from local tags. " +
            "The next major release will verify release tags against the publisher by default. " +
            "To keep today's behavior, set requireFreshTags to false: --no-require-fresh-tags, " +
            "\"requireFreshTags\": false in .digger, or digger { requireFreshTags.set(false) }. " +
            "To adopt the new default now, set it to true, adding tagRemote when the repository has more than one remote."
    }

    object Defaults {
        const val ANNOTATED_TAGS_ONLY = false
        const val REQUIRE_FRESH_TAGS = false
        val tagRegex: Regex = Regex(".*")
    }
}

internal data class ReleaseBoundaries(val head: ReleaseTag?, val previous: Sequence<ReleaseTag>)

internal fun List<ReleaseTag>.releaseBoundaries(head: String, history: Sequence<String>): ReleaseBoundaries {
    // Git lists aliases in preference order. Keep the first eligible name for each commit.
    val byCommit = distinctBy { it.commitId }.associateBy { it.commitId }
    val previous = if (byCommit.keys.all { it == head }) {
        emptySequence()
    } else {
        history.filterNot { it == head }.mapNotNull(byCommit::get)
    }
    return ReleaseBoundaries(byCommit[head], previous)
}
