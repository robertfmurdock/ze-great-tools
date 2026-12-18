@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitException
import com.zegreatrob.tools.adapter.git.ProcessError

private fun String.isSnapshot() = contains("SNAPSHOT")

@InternalToolsApi
fun TaggerCore.tag(
    version: String,
    releaseBranch: String?,
    userName: String?,
    userEmail: String?,
    allowDetachedHead: Boolean = false,
): TagResult {
    val tagState = checkTagExistence(version)
    if (tagState.existsOnSameCommit) return TagResult.Success
    val branchState = checkBranchState(releaseBranch, allowDetachedHead)
    val validationErrors = buildValidationErrors(version, releaseBranch, tagState, branchState)
    return validationErrors.toWarning() ?: createAndPushTag(version, userName, userEmail)
}

private fun List<String>.toWarning() = takeIf { it.isNotEmpty() }
    ?.joinToString(", ")
    ?.let(TagErrors::wrapper)
    ?.let(TagResult::Warning)

private data class TagState(
    val existsOnSameCommit: Boolean,
    val existsOnDifferentCommit: Boolean,
    val headTag: com.zegreatrob.tools.adapter.git.TagRef?,
)

private fun TaggerCore.checkTagExistence(version: String): TagState {
    val headTag = adapter.showTag("HEAD")
    val headCommit = adapter.headCommitId()
    val existingTag = adapter.listTags().find { it.name == version }
    return TagState(
        existsOnSameCommit = existingTag != null && existingTag.commitId == headCommit,
        existsOnDifferentCommit = existingTag != null && existingTag.commitId != headCommit,
        headTag = headTag,
    )
}

private data class BranchState(
    val headBranch: String,
    val isNotOnReleaseBranch: Boolean,
)

private fun TaggerCore.checkBranchState(releaseBranch: String?, allowDetachedHead: Boolean): BranchState {
    val headBranch = adapter.status().head
    val isDetachedHead = headBranch == "HEAD" || headBranch.startsWith("(detached")
    return BranchState(
        headBranch = headBranch,
        isNotOnReleaseBranch = headBranch != releaseBranch && !(allowDetachedHead && isDetachedHead),
    )
}

private fun buildValidationErrors(
    version: String,
    releaseBranch: String?,
    tagState: TagState,
    branchState: BranchState,
): List<String> {
    val isSnapshot = version.isSnapshot()
    val alreadyTagged = tagState.headTag != null && tagState.headTag.name != version
    return mapOf(
        isSnapshot to TagErrors.BEING_SNAPSHOT,
        alreadyTagged to TagErrors.alreadyTagged(tagState.headTag?.name),
        branchState.isNotOnReleaseBranch to TagErrors.skipMessageNotOnReleaseBranch(releaseBranch, branchState.headBranch),
        tagState.existsOnDifferentCommit to "Tag $version already exists on a different commit",
    ).filterKeys { it }.values.toList()
}

private fun TaggerCore.createAndPushTag(
    version: String,
    userName: String?,
    userEmail: String?,
): TagResult = try {
    adapter.newAnnotatedTag(version, "HEAD", userName, userEmail)
    adapter.pushTags()
    TagResult.Success
} catch (error: GitException) {
    TagResult.Failure(error.toUserMessage())
} catch (error: ProcessError) {
    TagResult.Failure(error.toUserMessage())
}
