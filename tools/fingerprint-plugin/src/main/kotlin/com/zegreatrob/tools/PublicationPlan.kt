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
    val changes = candidates.filterValues { it.changedFiles.isNotEmpty() }
        .mapValues { it.value.changedFiles.joinToString(prefix = "files ") }
    val reasons = advancementReasons(candidates.mapValues { it.value.references }, changes) { dependency, _ ->
        "references $dependency"
    }
    return candidates.mapValues { (id, candidate) ->
        val reason = reasons[id]
        if (reason == null) {
            Assignment(candidate.owner, previous.getValue(id), PublicationAction.RETAIN, "unchanged")
        } else {
            Assignment(candidate.owner, next, PublicationAction.ADVANCE, reason)
        }
    }
}

// Shared with the Tools release preview. Each caller verifies its inventory and retention evidence.
fun <T> advancementReasons(
    references: Map<T, Set<T>>,
    changes: Map<T, String>,
    referenceReason: (T, String) -> String,
): Map<T, String> {
    val reasons = changes.toMutableMap()
    do {
        val before = reasons.size
        references.forEach { (owner, dependencies) ->
            if (owner !in reasons) {
                val dependency = dependencies.firstOrNull { it in reasons }
                if (dependency != null) reasons[owner] = referenceReason(dependency, reasons.getValue(dependency))
            }
        }
    } while (before != reasons.size)
    return reasons
}
