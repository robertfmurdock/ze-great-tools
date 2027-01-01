package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper

fun cliYarnInputs(packageJson: String, lock: String): String {
    val manifest = JsonSlurper().parseText(packageJson) as Map<*, *>
    val roots = listOf("dependencies", "devDependencies", "optionalDependencies", "peerDependencies").flatMap { group ->
        (manifest[group] as? Map<*, *>).orEmpty().map { (name, range) -> "$name@$range" }
    }
    if ("# yarn lockfile v1" !in lock.lines()) return lock
    // Yarn Classic groups selectors on one line and indents dependency edges by four spaces.
    val entries = lock.trim().split(Regex("\n{2,}")).filterNot { it.startsWith("#") }
    val bySelector = entries.flatMap { entry ->
        entry.substringBefore('\n').removeSuffix(":").split(", ").map { it.trim('"') to entry }
    }.groupBy({ it.first }, { it.second })
    val pending = ArrayDeque(roots)
    val selected = sortedSetOf<String>()
    while (pending.isNotEmpty()) {
        val entry = bySelector[pending.removeFirst()]?.singleOrNull() ?: return lock
        if (selected.add(entry)) {
            entry.lineSequence().filter { it.startsWith("    ") }.forEach { line ->
                val edge = line.trim().split(" ", limit = 2)
                if (edge.size != 2) return lock
                val (name, range) = edge
                pending.add("${name.trim('"')}@${range.trim('"')}")
            }
        }
    }
    return selected.joinToString("\n\n")
}
