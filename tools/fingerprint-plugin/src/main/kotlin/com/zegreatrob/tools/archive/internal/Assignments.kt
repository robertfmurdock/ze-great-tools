package com.zegreatrob.tools.archive.internal

import com.zegreatrob.tools.archive.ArchivePublication
import com.zegreatrob.tools.archive.Channel
import com.zegreatrob.tools.archive.PublicationAssignment
import com.zegreatrob.tools.archive.digest
import com.zegreatrob.tools.archive.newer
import com.zegreatrob.tools.archive.stable
import org.gradle.api.Project
import java.io.File

val PublicationAssignment.estimatedBytes get() = selectedBytes

fun PublicationAssignment.assign(tools: Project) {
    projects.forEach { (path, assigned) -> tools.project(path).version = assigned }
}

fun PublicationAssignment.validateMetadata(manifest: File, version: String, tools: File): List<PublicationFile> {
    val rows = policy.publicationFiles(manifest, version, versions::get)
    val graph = policy.inventory(rows, tools, versions::get)
    require(graph.keys == versions.keys)
    require(rows.map { it.role } == files.map { it.role }) { "Publication files changed since preview" }
    return rows
}

fun PublicationAssignment.releaseVersions(current: String): PublicationVersions {
    val sorted = publications.toSortedMap(compareBy(Publication::channel, Publication::name))
    return PublicationVersions(current, sorted.mapValues { (_, number) -> Version(number, number) })
}

fun ArchivePublication.assignment(plan: File, manifest: File, candidate: String): PublicationAssignment {
    val lines = plan.readLines()
    val header = lines.first().split('\t')
    require(header.size == 8 && header[0] == "publication-plan-v1" && header[1] == candidate && header[3] == manifest.digest()) {
        "Plan does not match candidate or preview inventory"
    }
    val comparison = header[2]
    require(stable.matches(candidate) && stable.matches(comparison) && newer(candidate, comparison))
    val files = publicationFiles(manifest, if (comparison == "0.0.0" && header[5] == "full: first-release") candidate else comparison)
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
    val independentRows = decisions.filter { it[0] == "Portal" && it[1] == independentPlugin }
    require(if (independentPlugin == null) independentRows.isEmpty() else independentRows.size == 1 && independentRows.single()[3] != "remove") { "Invalid independent plugin assignment" }
    val central = decisions.filter { it[0] == "Central" }
    require(central.distinctBy { it[1] }.size == central.size)
    val portals = central.mapNotNull { row -> markerId(row[1])?.let { listOf(it, row[2], row[3]) } }
    require(decisions.filter { it[0] == "Portal" && it[1] != independentPlugin }.map { it.slice(1..3) }.sortedBy { it.first() } == portals.sortedBy { it.first() })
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
    return PublicationAssignment(this, candidate, projects, versions, publications, selected, files)
}

fun markerId(name: String) = name.substringBefore(':').takeIf { name == "$it:$it.gradle.plugin" }
