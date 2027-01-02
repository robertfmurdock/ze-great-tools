package com.zegreatrob.tools

data class PublicationOwner(val build: String, val project: String, val publication: String) {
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
    val changes = candidates.filterValues { it.changedFiles.isNotEmpty() }
        .mapValues { it.value.changedFiles.joinToString(prefix = "files ") }
    val versions = com.zegreatrob.tools.deliverer.selectVersions(candidates.mapValues { it.value.references }, previous, changes, next) { dependency, _ ->
        "references $dependency"
    }
    return versions.mapValues { (id, selection) ->
        val action = if (selection.advance) PublicationAction.ADVANCE else PublicationAction.RETAIN
        Assignment(candidates.getValue(id).owner, selection.version, action, selection.reason)
    }
}

// Shared with the Tools release preview. Each caller verifies its inventory and retention evidence.
fun <T> advancementReasons(
    references: Map<T, Set<T>>,
    changes: Map<T, String>,
    referenceReason: (T, String) -> String,
): Map<T, String> = com.zegreatrob.tools.deliverer.advancementReasons(references, changes, referenceReason)
