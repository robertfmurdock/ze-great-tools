package com.zegreatrob.tools

internal data class PublicationOwner(val build: String, val project: String, val publication: String) {
    override fun toString() = "$build $project $publication"
}

internal data class Candidate(
    val owner: PublicationOwner,
    val references: Set<Coordinate> = emptySet(),
    val changedFiles: Set<Role> = emptySet(),
    val dependencies: Set<Coordinate> = references,
)

internal enum class PublicationAction { ADVANCE, RETAIN }

internal data class Assignment(val owner: PublicationOwner, val version: String, val action: PublicationAction, val reason: String)

internal fun planPublications(
    candidates: Map<Coordinate, Candidate>,
    previous: Map<Coordinate, String>,
    next: String,
): Map<Coordinate, Assignment> {
    require(previous.keys == candidates.keys) { "Incomplete previous assignments" }
    require(next.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]*")) && next !in previous.values) { "Expected a fresh candidate version" }
    val reasons = advancementReasons(candidates)
    return candidates.mapValues { (id, candidate) ->
        val reason = reasons[id]
        if (reason == null) {
            Assignment(candidate.owner, previous.getValue(id), PublicationAction.RETAIN, "unchanged")
        } else {
            Assignment(candidate.owner, next, PublicationAction.ADVANCE, reason)
        }
    }
}

private fun advancementReasons(candidates: Map<Coordinate, Candidate>): Map<Coordinate, String> {
    val reasons = candidates.filterValues { it.changedFiles.isNotEmpty() }
        .mapValuesTo(mutableMapOf()) { it.value.changedFiles.joinToString(prefix = "files ") }
    do {
        val before = reasons.size
        candidates.forEach { (owner, candidate) ->
            candidate.references.firstOrNull { it in reasons }?.let { reasons.putIfAbsent(owner, "references $it") }
        }
    } while (before != reasons.size)
    return reasons
}
