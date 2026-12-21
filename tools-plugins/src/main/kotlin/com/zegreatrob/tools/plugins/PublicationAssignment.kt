package com.zegreatrob.tools.plugins

import java.io.File

internal data class PublicationAssignment(
    val projects: Map<String, String>,
    val versions: Map<String, String>,
    val publications: Map<Publication, String>,
    val selectedBytes: Long,
    val files: List<PublicationFile>,
)

internal fun publicationAssignment(plan: File, manifest: File, candidate: String): PublicationAssignment {
    val lines = plan.readLines()
    val header = lines.first().split('\t')
    require(header.size == 8 && header[0] == "publication-plan-v1" && header[1] == candidate && header[3] == manifest.digest()) {
        "Plan does not match candidate or preview inventory"
    }
    val comparison = header[2]
    require(stable.matches(candidate) && stable.matches(comparison) && newer(candidate, comparison))
    val files = publicationFiles(manifest, comparison)
    require(header[5] == "selective" || header[5].startsWith("full: "))
    val decisions = lines.drop(1).map { it.split('\t') }
    decisions.forEach { row ->
        require(row.size == 5 && row[0] in setOf("Central", "Portal"))
        val version = row[2]
        require(stable.matches(version))
        when (row[3]) {
            "advance" -> require(version == candidate)
            "retain", "remove" -> require(!newer(version, comparison))
            else -> error("Unknown publication action: $row")
        }
    }
    val dashboardRows = decisions.filter { it[0] == "Portal" && it[1] == dashboard.name }
    require(dashboardRows.size == 1 && dashboardRows.single()[3] != "remove") { "Expected one Dashboard assignment" }
    val central = decisions.filter { it[0] == "Central" }
    require(central.distinctBy { it[1] }.size == central.size)
    val portals = central.mapNotNull { row -> markerId(row[1])?.let { listOf(it, row[2], row[3]) } }
    require(decisions.filter { it[0] == "Portal" && it[1] != dashboard.name }.map { it.slice(1..3) }.sortedBy { it.first() } == portals.sortedBy { it.first() })
    val versions = central.filter { it[3] != "remove" }.associate { it[1] to it[2] }
    require(header[5] == "selective" || versions.values.all { it == candidate })
    val projects = files.groupBy { it.project }.mapValues { (path, rows) ->
        rows.map { versions[it.coordinate] ?: error("Missing assignment for ${it.coordinate}") }
            .distinct().singleOrNull() ?: error("Conflicting versions for $path")
    }
    require(versions.keys == files.map { it.coordinate }.toSet())
    val selected = files.filter { versions[it.coordinate] == candidate }.sumOf { it.bytes }
    require(selected == header[6].toLong() && files.sumOf { it.bytes } == header[7].toLong())
    val publications = decisions.filter { it[3] != "remove" }.associate { Publication(Channel.valueOf(it[0]), it[1]) to it[2] }
    return PublicationAssignment(projects, versions, publications, selected, files)
}
