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
    val requestedOnly = when (pushScope) {
        null, "all" -> false
        "requested" -> true
        else -> return TagResult.Failure("Invalid push scope '$pushScope'. Use all or requested.")
    }
    if (version.isSnapshot()) return TagResult.Warning(TagErrors.wrapper(TagErrors.BEING_SNAPSHOT))
    val target = try {
        calculationRecord(provenance, provenanceFile)?.verify(version, adapter.headCommitId())
    } catch (error: Exception) {
        return TagResult.Failure(error.message ?: "Cannot verify calculation")
    }
    val tagState = checkTagExistence(version, target ?: "HEAD")
    if (tagState.existsOnSameCommit) {
        return if (dryRun) TagResult.Preview("Tag '$version' already exists locally on this commit. Would skip push.") else TagResult.Success
    }
    val head = adapter.status().head
    val branch = head.takeUnless { it == "HEAD" || it.startsWith("(detached") }
    val wrongBranch = head != releaseBranch && !(allowDetachedHead && branch == null)
    buildValidationErrors(version, releaseBranch, tagState, head, wrongBranch).toWarning()?.let { return it }

    val publication = if (requestedOnly) {
        val remote = adapter.pushRemote(branch) ?: return TagResult.Failure("No configured push destination.")
        Publication.Requested(remote)
    } else {
        Publication.All
    }
    return if (dryRun) {
        publication.preview(version, target ?: adapter.headCommitId(), head)
    } else {
        createAndPushTag(version, userName, userEmail, target ?: "HEAD", publication)
    }
}

private sealed interface Publication {
    data object All : Publication
    data class Requested(val remote: String) : Publication
}

private fun Publication.preview(version: String, commit: String, head: String): TagResult.Preview {
    val tags = when (this) {
        Publication.All -> "all local tags, including unrelated tags"
        is Publication.Requested -> "only refs/tags/$version"
    }
    return TagResult.Preview(
        "Would create annotated tag '$version' at $commit on branch '$head'.\n" +
            "Would push $tags. Git selects the push destination from its configuration.",
    )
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

private fun buildValidationErrors(
    version: String,
    releaseBranch: String?,
    tagState: TagState,
    head: String,
    wrongBranch: Boolean,
): List<String> {
    val alreadyTagged = tagState.headTag != null && tagState.headTag.name != version
    return mapOf(
        alreadyTagged to TagErrors.alreadyTagged(tagState.headTag?.name),
        wrongBranch to TagErrors.skipMessageNotOnReleaseBranch(releaseBranch, head),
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
    when (publication) {
        Publication.All -> adapter.pushTags()
        is Publication.Requested -> adapter.pushTag(version, publication.remote)
    }
    TagResult.Success
} catch (error: GitException) {
    TagResult.Failure(error.toUserMessage())
} catch (error: ProcessError) {
    TagResult.Failure(error.toUserMessage())
}
