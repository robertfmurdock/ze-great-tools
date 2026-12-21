package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.digger.model.Contribution

fun MessageDigger.contribution(commitRefs: List<CommitRef>, warn: (String) -> Unit = {}): Contribution {
    val window = WindowClassifier(classifier, commitRefs, revertRegex, warn)
    val messageDigResults =
        commitRefs.map { commit ->
            commit.commitInspectionResult(digIntoMessage(commit.fullMessage, window.classify(commit)))
        }

    val lastCommit = commitRefs.firstOrNull()
    val firstCommit = commitRefs.lastOrNull()
    return Contribution(
        lastCommit = lastCommit?.id ?: "",
        firstCommit = firstCommit?.id ?: "",
        authors = allAuthors(messageDigResults),
        dateTime = lastCommit?.dateTime,
        firstCommitDateTime = firstCommit?.dateTime,
        ease = messageDigResults.mapNotNull { it.ease }.maxOrNull(),
        storyIds = mergedStoryIds(messageDigResults),
        semver = messageDigResults.mapNotNull { it.semver }.highestPrioritySemver()?.toString(),
        label = null,
        tagName = null,
        tagDateTime = null,
        commitCount = commitRefs.count(),
    )
}

private fun allAuthors(messageDigResults: List<CommitInspectionResult>) = messageDigResults
    .flatMap(CommitInspectionResult::authors)
    .map { it.lowercase() }
    .toSet()
    .sorted()
    .toList()

private fun mergedStoryIds(newestFirstResults: List<CommitInspectionResult>) = newestFirstResults
    .asReversed()
    .flatMap(CommitInspectionResult::storyIds)
    .distinct()

private fun CommitRef.commitInspectionResult(digResult: MessageDigResult) = CommitInspectionResult(
    storyIds = digResult.storyIds,
    ease = digResult.ease,
    authors = listOf(committerEmail, authorEmail) + digResult.coauthors,
    semver = digResult.semver,
)
