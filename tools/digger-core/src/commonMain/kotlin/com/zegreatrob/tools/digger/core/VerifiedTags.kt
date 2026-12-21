package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.TagRef

@InternalToolsApi
class TagVerificationFailure(val code: String, override val message: String) : RuntimeException(message)

internal fun GitAdapter.verifiedTags(pattern: Regex, requested: String?): List<TagRef> {
    val remote = publisher(requested)
    val local = readInventory { tagObjects() }.filterKeys { pattern.matches(it.name) }
    val published = readInventory { advertisedTags(remote) }.filterKeys(pattern::matches)
    val ids = local.mapKeys { it.key.name }
    if (ids != published) throw mismatch(remote, ids, published)
    return local.keys.toList()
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
    throw TagVerificationFailure("TAG_VERIFICATION_FAILED", "Cannot verify release tags. Check local refs, publisher access and credentials, then rerun Digger.")
}
