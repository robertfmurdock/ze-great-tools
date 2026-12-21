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
    private val requireFreshTags: Boolean = Defaults.REQUIRE_FRESH_TAGS,
    private val tagRemote: String? = null,
) {
    private fun matchingTags() = gitWrapper.matchingTags(tagRegex, annotatedTagsOnly, requireFreshTags, tagRemote)

    private fun warnIfShallow() {
        if (gitWrapper.repositoryDepth() == RepositoryDepth.SHALLOW) {
            warn("WARNING: This checkout is shallow. Digger may omit stories and credits. Fetch full history and tags, then rerun Digger.")
        }
    }

    fun currentContributionData() = with(gitWrapper) {
        val tags = matchingTags()
        warnIfShallow()
        if (tags.isEmpty()) return@with contribution(null, log())
        val head = headCommitId()
        val current = tags.firstOrNull { it.commitId == head }
        val previous = tags.inHistory(historyIds(head)).firstOrNull { it.commitId != head }
        contribution(current, currentContributionCommits(previous))
    }

    fun allContributionData() = with(gitWrapper) {
        val tags = matchingTags()
        warnIfShallow()
        allContributionCommits(tags, if (tags.isEmpty()) log() else releaseHistory()).map { (tag, commits) -> contribution(tag, commits) }
    }

    private fun contribution(tag: ReleaseTag?, commits: List<CommitRef>) = messageDigger.contribution(commits).copy(
        label = label,
        tagName = tag?.ref?.name,
        tagDateTime = tag?.dateTime,
    )

    object Defaults {
        const val ANNOTATED_TAGS_ONLY = false
        const val REQUIRE_FRESH_TAGS = false
        val tagRegex: Regex = Regex(".*")
    }
}

internal fun List<ReleaseTag>.inHistory(ids: Sequence<String>): Sequence<ReleaseTag> {
    val byCommit = distinctBy { it.commitId }.associateBy { it.commitId }
    return ids.mapNotNull(byCommit::get)
}
