package com.zegreatrob.tools.deliverer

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

data class Selection(val version: String, val advance: Boolean, val reason: String)

fun <T> selectVersions(
    references: Map<T, Set<T>>,
    previous: Map<T, String>,
    changes: Map<T, String>,
    next: String,
    referenceReason: (T, String) -> String,
): Map<T, Selection> {
    require(previous.keys == references.keys) { "Incomplete previous assignments" }
    require(validVersion(next) && next !in previous.values) { "Expected a fresh candidate version" }
    val reasons = advancementReasons(references, changes, referenceReason)
    return references.mapValues { (id, _) ->
        reasons[id]?.let { Selection(next, true, it) } ?: Selection(previous.getValue(id), false, "unchanged")
    }
}

private fun validVersion(value: String) = value.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]*"))

fun plan(
    references: Map<String, Set<String>>,
    candidate: String,
    identity: List<String>,
    previous: List<String>,
    comparison: List<String>,
): Map<String, Selection> {
    require(references.isNotEmpty()) { "Select publications" }
    references.forEach { (id, targets) ->
        require(id.matches(Regex("[a-zA-Z0-9_.-]+:[a-zA-Z0-9_.-]+")) && references.keys.containsAll(targets)) { "Invalid publication or managed reference at $id" }
    }
    if (identity.isEmpty()) {
        require(previous.isEmpty() && comparison.isEmpty() && validVersion(candidate)) { "Expected a uniform release" }
        return references.mapValues { Selection(candidate, true, "uniform") }
    }
    require(identity.size == 3 && identity.none(String::isBlank) && identity[0] != identity[1]) { "Expected baseline, revision and scope" }
    val versions = previous.rows(listOf("release-v1", identity.first())).mapValues { (_, fields) ->
        fields.single().also { require(validVersion(it)) { "Invalid previous version" } }
    }
    val findings = comparison.rows(listOf("comparison-v1") + identity)
    require(findings.keys == references.keys) { "Incomplete comparison" }
    val changes = findings.mapNotNull { (id, fields) ->
        when {
            fields == listOf("unchanged") -> null
            fields.size == 2 && fields.first() == "changed" && fields.last().isNotBlank() -> id to fields.last()
            else -> error("Invalid comparison for $id")
        }
    }.toMap()
    return selectVersions(references, versions, changes, candidate) { target, _ -> "references $target" }
}

private fun List<String>.rows(header: List<String>): Map<String, List<String>> {
    require(firstOrNull()?.split('\t') == header) { "Expected $header" }
    return buildMap {
        drop(1).forEach { line ->
            val fields = line.split('\t')
            require(put(fields.first(), fields.drop(1)) == null) { "Duplicate publication ${fields.first()}" }
        }
    }
}
