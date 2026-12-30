package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.ReleaseTag
import com.zegreatrob.tools.adapter.git.RepositoryDepth

@InternalToolsApi
@OptIn(ExperimentalVersionOverloading::class)
class DiggerCore(
    private val label: String?,
    private val gitWrapper: GitAdapter,
    private val messageDigger: MessageDigger,
    private val warn: (String) -> Unit,
    private val tagRegex: Regex = Defaults.tagRegex,
    private val annotatedTagsOnly: Boolean = Defaults.ANNOTATED_TAGS_ONLY,
    private val requireFreshTags: Boolean? = null,
    private val tagRemote: String? = null,
    @IntroducedAt("5.30.0") private val includeCommitIds: Boolean = false,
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
        if (tags.isEmpty()) return@with contribution(null, null, log())
        val head = headCommitId()
        val boundaries = tags.releaseBoundaries(head, historyIds(head))
        val previous = boundaries.previous.firstOrNull()
        contribution(boundaries.head, previous, currentContributionCommits(previous))
    }

    fun release(tag: String?) = with(gitWrapper) {
        if (tag == null) return@with currentContributionData()
        val tags = matchingTags()
        if (repositoryDepth() == RepositoryDepth.SHALLOW) {
            throw ReleaseQueryFailure("SHALLOW_HISTORY", "Cannot select release '$tag' in a shallow checkout. Fetch full history and tags.")
        }
        val head = headCommitId()
        val (selected, previous) = tags.releaseBoundaries(head, historyIds(head)).named(tag)
        contribution(selected, previous, gitRange(selected.commitId, previous?.commitId))
    }

    fun allContributionData() = with(gitWrapper) {
        val tags = matchingTags()
        warnIfShallow()
        allContributionCommits(tags, if (tags.isEmpty()) log() else releaseHistory()).map { (tag, previous, commits) ->
            contribution(tag, previous, commits)
        }
    }

    private fun contribution(tag: ReleaseTag?, previous: ReleaseTag?, commits: List<CommitRef>) = messageDigger.contribution(commits, warn).copy(
        label = label,
        tagName = tag?.ref?.name,
        tagDateTime = tag?.dateTime,
        previousTagName = previous?.ref?.name,
        previousTagCommit = previous?.commitId,
        commitIds = if (includeCommitIds) commits.map(CommitRef::id) else null,
    )

    companion object {
        const val FRESH_TAGS_DEFAULT_CHANGE = "The requireFreshTags default was used. It lets Digger report from local tags. " +
            "The next major release will verify release tags against the publisher by default. " +
            "In Gradle, set the value before its first read. " +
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

@InternalToolsApi
class ReleaseQueryFailure(val code: String, override val message: String) : RuntimeException(message)

internal data class ReleaseBoundaries(val head: ReleaseTag?, val previous: Sequence<ReleaseTag>)

private fun ReleaseBoundaries.named(tag: String): Pair<ReleaseTag, ReleaseTag?> {
    val releases = listOfNotNull(head).asSequence() + previous
    val window = releases.dropWhile { it.ref.name != tag }.take(2).toList()
    val selected = window.firstOrNull()
        ?: throw ReleaseQueryFailure("UNKNOWN_RELEASE", "No matching release '$tag' in the history of HEAD.")
    return selected to window.getOrNull(1)
}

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
