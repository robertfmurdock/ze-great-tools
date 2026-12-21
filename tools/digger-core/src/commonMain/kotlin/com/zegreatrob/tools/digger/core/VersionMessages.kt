package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.CommitRef

@InternalToolsApi
class InvalidRevert(override val message: String) : IllegalArgumentException(message)

@InternalToolsApi
fun List<CommitRef>.resolveReverts(revertRegex: Regex?, warn: (String) -> Unit): (CommitRef) -> String? {
    if (revertRegex == null) return CommitRef::fullMessage
    val pattern = Regex(revertRegex.pattern, revertRegex.options + RegexOption.MULTILINE)
    if ("?<commitId>" !in pattern.pattern) throw InvalidRevert("revertRegex requires a named commitId group.")
    val instructions = mapNotNull { commit -> pattern.target(commit)?.let { commit.id to it } }.toMap()
    if (instructions.isEmpty()) return CommitRef::fullMessage
    val commits = associateBy(CommitRef::id)
    val reverts = instructions.filter { (id, target) ->
        if (target !in commits) warn("Revert $id target $target is outside this window or unknown. Keeping normal version classification.")
        target in commits
    }
    val byTarget = reverts.entries.associate { (id, target) -> target to id }
    reverts.forEach { (id, target) ->
        commits.validateTarget(id, target, reverts, byTarget.getValue(target))
    }
    return { commit ->
        when (commit.id) {
            in byTarget -> null
            in reverts -> commit.withoutQuotedSubject(commits.getValue(reverts.getValue(commit.id)))
            else -> commit.fullMessage
        }
    }
}

private fun Regex.target(commit: CommitRef): String? {
    val matches = findAll(commit.fullMessage).take(2).toList()
    if (matches.isEmpty()) return null
    if (matches.size > 1) throw InvalidRevert("Revert ${commit.id} has multiple matches for revertRegex. Specify one target.")
    val target = matches.single().groups["commitId"]?.value.orEmpty().lowercase()
    if (target.length != commit.id.length || !target.matches(objectId)) {
        throw InvalidRevert("Revert ${commit.id} requires a full commit ID in commitId. Found '$target'.")
    }
    return target
}

private val objectId = Regex("[0-9a-f]{40}|[0-9a-f]{64}")

private fun Map<String, CommitRef>.validateTarget(id: String, target: String, instructions: Map<String, String>, first: String) {
    if (!hasAncestor(id, target)) throw InvalidRevert("Revert $id must target an ancestor. Check $target.")
    if (target in instructions) throw InvalidRevert("Revert $id targets another cancellation ($target). Chains are unsupported.")
    if (first != id) throw InvalidRevert("Revert $id targets $target, already cancelled by $first.")
}

private fun Map<String, CommitRef>.hasAncestor(id: String, target: String): Boolean {
    val pending = ArrayDeque(getValue(id).parents)
    val visited = mutableSetOf<String>()
    while (pending.isNotEmpty()) {
        val parent = pending.removeFirst()
        if (parent == target) return true
        if (visited.add(parent)) get(parent)?.let { pending.addAll(it.parents) }
    }
    return false
}

private fun CommitRef.withoutQuotedSubject(target: CommitRef): String {
    val subject = fullMessage.substringBefore('\n')
    val copied = "Revert \"${target.fullMessage.substringBefore('\n')}\""
    return subject.replaceFirst(copied, "Revert \"\"") + fullMessage.substring(subject.length)
}
