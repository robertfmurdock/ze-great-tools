package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.RepositoryDepth
import com.zegreatrob.tools.adapter.git.TagRef

@InternalToolsApi
class DiggerCore(
    private val label: String?,
    private val gitWrapper: GitAdapter,
    private val messageDigger: MessageDigger,
    private val warn: (String) -> Unit,
    private val tagRegex: Regex = Defaults.tagRegex,
    private val requireFreshTags: Boolean = Defaults.REQUIRE_FRESH_TAGS,
    private val tagRemote: String? = null,
) {
    private fun matchingTags() = if (requireFreshTags) {
        gitWrapper.verifiedTags(tagRegex, tagRemote)
    } else {
        gitWrapper.listTags().filter { tagRegex.matches(it.name) }
    }

    private fun warnIfShallow() {
        if (gitWrapper.repositoryDepth() == RepositoryDepth.SHALLOW) {
            warn("WARNING: This checkout is shallow. Digger may omit stories and credits. Fetch full history and tags, then rerun Digger.")
        }
    }

    fun currentContributionData() = with(gitWrapper) {
        val (currentTag, previousTag) = currentRelevantTags(
            headCommitId = headCommitId(),
            lastTwoTags = matchingTags().take(2),
        )
        warnIfShallow()
        contribution(currentTag, currentContributionCommits(previousTag))
    }

    private fun currentRelevantTags(
        headCommitId: String,
        lastTwoTags: List<TagRef>,
    ) = lastTwoTags.getOrNull(0).let { latestTag ->
        if (latestTag?.commitId == headCommitId) {
            latestTag to lastTwoTags.getOrNull(1)
        } else {
            null to latestTag
        }
    }

    fun allContributionData() = with(gitWrapper) {
        val tags = matchingTags()
        warnIfShallow()
        allContributionCommits(tags, log()).map { (tag, commits) -> contribution(tag, commits) }
    }

    private fun contribution(tag: TagRef?, commits: List<CommitRef>) = messageDigger.contribution(commits).copy(
        label = label,
        tagName = tag?.name,
        tagDateTime = tag?.dateTime,
    )

    object Defaults {
        const val REQUIRE_FRESH_TAGS = false
        val tagRegex: Regex = Regex(".*")
    }
}
