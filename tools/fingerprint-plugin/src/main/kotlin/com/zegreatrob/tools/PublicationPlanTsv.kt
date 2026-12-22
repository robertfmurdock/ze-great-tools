package com.zegreatrob.tools

import java.io.File

private const val PLAN_HEADER = "coordinate\tversion\taction\treason\tbuild\tproject\tpublication"

internal fun File.writeDecisions(plan: Map<Coordinate, Assignment>) {
    writeText(plan.decisionText())
}

internal fun Map<Coordinate, Assignment>.decisionText(): String {
    val rows = map { (id, assignment) ->
        val (owner, version, action, reason) = assignment
        listOf(id, version, action.name.lowercase(), reason, owner.build, owner.project, owner.publication).joinToString("\t")
    }
    return rows.sorted().joinToString("\n", prefix = "$PLAN_HEADER\n", postfix = "\n")
}

internal fun File.decisions(): Map<Coordinate, Assignment> = readLines().decisions()

internal fun List<String>.decisions(): Map<Coordinate, Assignment> {
    val lines = this
    require(lines.firstOrNull() == PLAN_HEADER) { "Invalid publication plan header" }
    return buildMap {
        lines.drop(1).forEachIndexed { index, line ->
            val fields = line.split('\t')
            require(fields.size == 7 && fields.none(String::isBlank)) { "Invalid plan row ${index + 2}" }
            val parts = fields[0].split(':')
            require(parts.size == 2) { "Invalid coordinate ${fields[0]}" }
            val id = Coordinate(parts[0], parts[1])
            require(id !in this) { "Duplicate assignment for $id" }
            val action = PublicationAction.entries.single { it.name.lowercase() == fields[2] }
            val owner = PublicationOwner(fields[4], fields[5], fields[6])
            put(id, Assignment(owner, fields[1], action, fields[3]))
        }
    }
}
