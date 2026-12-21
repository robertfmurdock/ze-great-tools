package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.ProcessError
import com.zegreatrob.tools.adapter.git.PublisherTimeout
import com.zegreatrob.tools.adapter.git.ReleaseTag
import com.zegreatrob.tools.adapter.git.TagObject

@InternalToolsApi
class TagVerificationFailure(val code: String, override val message: String) : RuntimeException(message)

internal fun GitAdapter.matchingTags(
    pattern: Regex,
    annotatedOnly: Boolean,
    verify: Boolean,
    requested: String?,
): List<ReleaseTag> {
    fun eligible(ref: TagObject) = pattern.matches(ref.name) && (!annotatedOnly || ref.annotated)
    val tags = if (verify) readInventory { releaseTags() } else releaseTags()
    val local = tags.filter { eligible(it.ref) }
    if (verify) {
        val remote = publisher(requested)
        val published = publisherInventory(remote).filter(::eligible).associate { it.name to it.id }
        val ids = local.associate { it.ref.name to it.ref.id }
        if (ids != published) throw mismatch(remote, ids, published)
    }
    return local
}

private fun GitAdapter.publisher(requested: String?): String {
    val names = readInventory { remoteNames() }
    val remote = requested ?: names.singleOrNull()
    if (remote == null || remote !in names || remote.startsWith("-") || remote == ".") {
        throw TagVerificationFailure(
            "TAG_VERIFICATION_FAILED",
            "Choose a configured publisher with --tag-remote or tagRemote. Inspect git remote -v and rerun Digger.",
        )
    }
    return remote
}

private fun mismatch(remote: String, ids: Map<String, String>, published: Map<String, String>): TagVerificationFailure {
    val differences = buildList {
        describe("missing locally", published.keys - ids.keys)
        describe("local only", ids.keys - published.keys)
        describe("different tag objects", ids.keys.intersect(published.keys).filter { ids[it] != published[it] })
    }
    return TagVerificationFailure(
        "TAG_MISMATCH",
        "Release tags disagree with $remote (${differences.joinToString("; ")}). " +
            "Compare git show-ref --tags with git ls-remote --tags --refs -- $remote. " +
            "Restore missing tags with git fetch --no-tags $remote tag <name>, review conflicts and rerun Digger.",
    )
}

private fun MutableList<String>.describe(kind: String, names: Collection<String>) {
    if (names.isNotEmpty()) add("$kind: ${names.sorted().joinToString()}")
}

private fun <T> readInventory(read: () -> T): T = try {
    read()
} catch (_: Exception) {
    throw TagVerificationFailure("TAG_VERIFICATION_FAILED", "Cannot inspect local release tags. Check git remote -v and git show-ref --tags, then rerun Digger.")
}

private fun GitAdapter.publisherInventory(remote: String) = try {
    advertisedTags(remote)
} catch (_: PublisherTimeout) {
    throw publisherTimeout(remote)
} catch (error: ProcessError) {
    throw publisherFailure(remote, error.stderr.lowercase())
} catch (_: Exception) {
    throw TagVerificationFailure("TAG_VERIFICATION_FAILED", "Cannot read release tags from $remote. Inspect git ls-remote --tags --refs -- $remote.")
}

private fun publisherTimeout(remote: String) = TagVerificationFailure(
    "TAG_PUBLISHER_TIMEOUT",
    "Release tag query to $remote timed out. Check connectivity and credential helpers, then rerun Digger.",
)

private fun publisherFailure(remote: String, error: String): TagVerificationFailure {
    val message = "Cannot verify release tags with $remote."
    return when {
        "host key verification failed" in error -> TagVerificationFailure(
            "TAG_HOST_KEY_FAILED",
            "$message Verify the publisher's SSH host key and configure known_hosts before retrying.",
        )

        "authentication failed" in error || "permission denied (" in error || "terminal prompts disabled" in error ||
            "could not read username" in error || "could not read password" in error -> TagVerificationFailure(
            "TAG_AUTHENTICATION_FAILED",
            "$message Configure noninteractive Git credentials or an SSH key with read access and rerun Digger.",
        )

        "timed out" in error -> publisherTimeout(remote)

        else -> TagVerificationFailure(
            "TAG_PUBLISHER_UNAVAILABLE",
            "$message Check the remote URL, connectivity and read access with git ls-remote --tags --refs -- $remote.",
        )
    }
}
