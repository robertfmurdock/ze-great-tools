package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

internal data class PublicationPayload(val bytes: Long, val references: Set<String>)

private val digestPattern = Regex("[a-f0-9]{64}")
private val identifier = Regex("[A-Za-z0-9_][A-Za-z0-9_.-]*")

private fun currentFile(line: String, version: String): List<String> {
    val fields = line.split('\t')
    require(
        fields.size == 10 && fields[0] == ":tools" && identifier.matches(fields[1].removePrefix(":")) &&
            fields.slice(2..4).all(identifier::matches) && fields[5] == version && fields[6].isNotBlank() &&
            fields[8].toLongOrNull()?.let { it >= 0 && it.toString() == fields[8] } == true && digestPattern.matches(fields[9]),
    ) { "Invalid current publication file: $line" }
    return fields
}

internal fun inventory(manifest: File, tools: File, version: String): Map<String, PublicationPayload> {
    val lines = manifest.readLines()
    require(lines.first() == "publication-fingerprints-v1\t$version\tdefault\tcomplete" && lines.size > 1)
    val rows = lines.drop(1).map { currentFile(it, version) }
    val graph = rows.groupBy { "${it[3]}:${it[4]}" }.toSortedMap().mapValues { (name, files) ->
        val owner = files.first().take(3)
        require(files.all { it.take(3) == owner })
        require(files.distinctBy { it[6] to it[7] }.size == files.size)
        val directory = tools.resolve(owner[1].removePrefix(":")).resolve("build/publications/${owner[2]}")
        val pom = directory.resolve("pom-default.xml")
        require(files.single { it[6] == "pom" }[9] == pom.digest())
        val references = pomReferences(pom, name, version).toMutableSet()
        files.singleOrNull { it[6] == "module" }?.let {
            val module = directory.resolve("module.json")
            require(it[9] == module.digest())
            references.addAll(moduleReferences(module, version))
        }
        PublicationPayload(files.sumOf { it[8].toLong() }, references.toSortedSet())
    }
    graph.forEach { (name, payload) ->
        payload.references.forEach { require(it in graph) { "Unresolved Tools reference $name -> $it" } }
    }
    return graph
}

private const val TOOLS_GROUP = "com.zegreatrob.tools"

private fun Element.field(name: String) = getElementsByTagName(name).item(0).textContent

private fun pomReferences(file: File, name: String, version: String): Set<String> {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    val pom = factory.newDocumentBuilder().parse(file).documentElement
    require("${pom.field("groupId")}:${pom.field("artifactId")}" == name && pom.field("version") == version)
    val dependencies = pom.getElementsByTagName("dependency")
    return (0 until dependencies.length).mapNotNull { index ->
        val dependency = dependencies.item(index) as Element
        if (dependency.field("groupId") != TOOLS_GROUP) return@mapNotNull null
        require(dependency.field("version") == version) { "Unexpected Tools dependency version in $name" }
        "$TOOLS_GROUP:${dependency.field("artifactId")}"
    }.toSet()
}

private fun moduleReferences(file: File, version: String) = buildSet {
    val module = JsonSlurper().parse(file) as Map<*, *>
    fun reference(value: Any?) {
        val target = value as Map<*, *>
        if (target["group"] != TOOLS_GROUP) return
        val requested = target["version"]
        require(requested == version || (requested as? Map<*, *>)?.get("requires") == version) { "Unexpected Tools version in $file" }
        add("$TOOLS_GROUP:${target["module"]}")
    }
    reference(module["component"])
    for (variant in module["variants"] as List<*>) {
        val fields = variant as Map<*, *>
        fields["available-at"]?.let(::reference)
        for (key in listOf("dependencies", "dependencyConstraints")) {
            (fields[key] as? List<*>)?.forEach(::reference)
        }
    }
}
