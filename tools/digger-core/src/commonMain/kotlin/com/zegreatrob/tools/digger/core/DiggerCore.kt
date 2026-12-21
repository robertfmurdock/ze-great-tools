package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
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
) {
    private fun reportTags(): List<TagRef> {
        val tags = gitWrapper.listTags()
        if (gitWrapper.repositoryDepth() == RepositoryDepth.SHALLOW) {
            warn("WARNING: This checkout is shallow. Digger may omit stories and credits. Fetch full history and tags, then rerun Digger.")
        }
        return tags.filter { tagRegex.matches(it.name) }
    }

    fun currentContributionData() = with(gitWrapper) {
        val (currentTag, previousTag) = currentRelevantTags(
            headCommitId = headCommitId(),
            lastTwoTags = reportTags().take(2),
        )
        messageDigger.contribution(currentContributionCommits(previousTag))
            .copy(
                label = label,
                tagName = currentTag?.name,
                tagDateTime = currentTag?.dateTime,
            )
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

    fun allContributionData() = gitWrapper
        .allContributionCommits(reportTags(), gitWrapper.log())
        .map { range -> range.first to messageDigger.contribution(range.second) }
        .map { (tag, contribution) ->
            contribution.copy(
                label = label,
                tagName = tag?.name,
                tagDateTime = tag?.dateTime,
            )
        }

    object Defaults {
        val tagRegex: Regex = Regex(".*")
    }
}
