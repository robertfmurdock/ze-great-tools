package com.zegreatrob.tools.fingerprint

import java.io.File

internal fun row(vararg fields: String) = fields.joinToString("\t") {
    it.replace("%", "%25").replace("\t", "%09").replace("\r", "%0D").replace("\n", "%0A")
}

internal class ProjectEvidence(private val build: String, index: List<String>) {
    private val owners = mutableMapOf<String, MutableSet<String>>()
    private val rows = mutableListOf<String>()

    init {
        var path = ""
        index.forEach { line ->
            if (line.startsWith(":")) {
                path = line
                rows.add(row(build, path, "project"))
            } else {
                owners.getOrPut(line) { mutableSetOf() }.add(path)
            }
        }
    }

    fun artifactOwner(file: File) = "$build ${owners["ARTIFACT|${file.toURI()}"]?.joinToString() ?: ":"}"

    fun record(kind: String, file: File, name: String, hash: String) {
        val key = "${kind.uppercase()}|${file.toURI()}"
        (owners[key] ?: setOf("@build")).forEach { path ->
            rows.add(row(build, path, kind, name, hash))
        }
    }

    fun render() = rows.sorted().joinToString("\n", postfix = "\n")
}
