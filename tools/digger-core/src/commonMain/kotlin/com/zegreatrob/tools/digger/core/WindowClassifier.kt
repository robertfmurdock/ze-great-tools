package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.CommitRef

@InternalToolsApi
class InvalidRevert(override val message: String) : IllegalArgumentException(message)

@InternalToolsApi
class WindowClassifier(
    private val classifier: CommitSubjectClassifier,
    commits: List<CommitRef>,
    revertRegex: Regex?,
    warn: (String) -> Unit,
) {
    private val targets = commits.resolveTargets(revertRegex, warn)
    private val cancelledBy = targets.entries.associate { (id, target) -> target.id to id }

    init {
        targets.forEach { (id, target) ->
            if (target.id in targets) throw InvalidRevert("Revert $id targets another cancellation (${target.id}). Chains are unsupported.")
            val first = cancelledBy.getValue(target.id)
            if (first != id) throw InvalidRevert("Revert $id targets ${target.id}, already cancelled by $first.")
        }
    }

    fun classify(commit: CommitRef, unmarked: SemverType? = null): SemverType? {
        if (commit.id in cancelledBy) return null
        val target = targets[commit.id]
        val message = if (target == null) commit.fullMessage else commit.withoutQuotedSubject(target)
        return classifier.classify(message) ?: unmarked
    }
}

private fun List<CommitRef>.resolveTargets(revertRegex: Regex?, warn: (String) -> Unit): Map<String, CommitRef> {
    if (revertRegex == null) return emptyMap()
    val pattern = Regex(revertRegex.pattern, revertRegex.options + RegexOption.MULTILINE)
    if ("?<commitId>" !in pattern.pattern) throw InvalidRevert("revertRegex requires a named commitId group.")
    val commits by lazy { associateBy(CommitRef::id) }
    return mapNotNull { revert ->
        val id = pattern.target(revert) ?: return@mapNotNull null
        val target = commits[id]
        when {
            target == null -> {
                warn("Revert ${revert.id} target $id is outside this window or unknown. Keeping normal version classification.")
                null
            }

            !commits.hasAncestor(revert.id, id) -> throw InvalidRevert("Revert ${revert.id} must target an ancestor. Check $id.")

            else -> revert.id to target
        }
    }.toMap()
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
