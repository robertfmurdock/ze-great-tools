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
    provenance: String = "disabled",
    provenanceFile: String? = null,
    pushScope: String? = null,
    dryRun: Boolean = false,
): TagResult {
    val scope = when (pushScope) {
        null, "all" -> PushScope.ALL
        "requested" -> PushScope.REQUESTED
        else -> return TagResult.Failure("Invalid push scope '$pushScope'. Use all or requested.")
    }
    val target = try {
        calculationRecord(provenance, provenanceFile)?.verify(version, adapter.headCommitId())
    } catch (error: Exception) {
        return TagResult.Failure(error.message ?: "Cannot verify calculation")
    }
    val tagState = checkTagExistence(version, target ?: "HEAD")
    if (tagState.existsOnSameCommit) {
        return if (dryRun) TagResult.Preview("Tag '$version' already exists locally on this commit. Would skip push.") else TagResult.Success
    }
    val branchState = checkBranchState(releaseBranch, allowDetachedHead)
    val validationErrors = buildValidationErrors(version, releaseBranch, tagState, branchState)
    validationErrors.toWarning()?.let { return it }
    val branch = branchState.headBranch
    val publication = when (scope) {
        PushScope.ALL -> Publication("all local tags, including unrelated tags", adapter::pushTags)

        PushScope.REQUESTED -> {
            val remote = adapter.pushRemote(branch) ?: return TagResult.Failure("No configured push destination.")
            Publication("only refs/tags/$version") { adapter.pushTag(version, remote) }
        }
    }
    if (dryRun) {
        return TagResult.Preview(
            "Would create annotated tag '$version' at ${target ?: adapter.headCommitId()} on branch '$branch'.\n" +
                "Would push ${publication.description}. Git selects the push destination from its configuration.",
        )
    }
    return createAndPushTag(version, userName, userEmail, target ?: "HEAD", publication)
}

private data class Publication(val description: String, val push: () -> Unit)

private enum class PushScope {
    ALL,
    REQUESTED,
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

private fun TaggerCore.checkTagExistence(version: String, target: String): TagState {
    val headTag = adapter.showTag(target)
    val headCommit = if (target == "HEAD") adapter.headCommitId() else target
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
    target: String,
    publication: Publication,
): TagResult = try {
    adapter.newAnnotatedTag(version, target, userName, userEmail)
    publication.push()
    TagResult.Success
} catch (error: GitException) {
    TagResult.Failure(error.toUserMessage())
} catch (error: ProcessError) {
    TagResult.Failure(error.toUserMessage())
}
