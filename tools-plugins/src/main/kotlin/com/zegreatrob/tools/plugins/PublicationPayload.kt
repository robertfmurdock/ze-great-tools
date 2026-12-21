package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

internal data class PublicationPayload(val bytes: Long, val references: Set<String>)

private val digestPattern = Regex("[a-f0-9]{64}")
private val identifier = Regex("[A-Za-z0-9_][A-Za-z0-9_.-]*")

internal class PublicationFile(val line: String) {
    private val fields = line.split('\t')

    init {
        require(
            fields.size == 10 && fields[0] == ":tools" && identifier.matches(fields[1].removePrefix(":")) &&
                fields.slice(2..4).all(identifier::matches) && identifier.matches(fields[6]) &&
                (fields[7].isEmpty() || identifier.matches(fields[7])) &&
                fields[8].toLongOrNull()?.let { it >= 0 && it.toString() == fields[8] } == true && digestPattern.matches(fields[9]),
        ) { "Invalid current publication file: $line" }
    }

    val project = fields[1]
    val publication = fields[2]
    val coordinate = "${fields[3]}:${fields[4]}"
    val version = fields[5]
    val extension = fields[6]
    val role = fields.take(5) + fields.slice(6..7)
    val bytes = fields[8].toLong()
    val digest = fields[9]

    fun directory(tools: File) = tools.resolve(project.removePrefix(":")).resolve("build/publications/$publication")

    fun mavenPath(): String {
        val classifier = fields[7].takeIf { it.isNotEmpty() }?.let { "-$it" }.orEmpty()
        return "${fields[3].replace('.', '/')}/${fields[4]}/$version/${fields[4]}-$version$classifier.$extension"
    }
}

internal fun publicationFiles(manifest: File, version: String, assigned: (String) -> String? = { version }): List<PublicationFile> {
    val lines = manifest.readLines()
    require(lines.first() == "publication-fingerprints-v1\t$version\tdefault\tcomplete" && lines.size > 1)
    return lines.drop(1).map(::PublicationFile).onEach {
        require(it.version == assigned(it.coordinate)) { "Invalid current publication file version for ${it.coordinate}" }
    }
}

internal fun inventory(manifest: File, tools: File, version: String) = inventory(publicationFiles(manifest, version), tools) { version }

internal fun inventory(rows: List<PublicationFile>, tools: File, assigned: (String) -> String?): Map<String, PublicationPayload> {
    val graph = rows.groupBy { it.coordinate }.toSortedMap().mapValues { (name, files) ->
        val owner = files.first()
        require(files.all { it.project == owner.project && it.publication == owner.publication })
        require(files.distinctBy { it.role }.size == files.size)
        val directory = owner.directory(tools)
        val pom = directory.resolve("pom-default.xml")
        require(files.single { it.extension == "pom" }.digest == pom.digest())
        val references = pomReferences(pom, name, owner.version, assigned).toMutableSet()
        files.singleOrNull { it.extension == "module" }?.let {
            val module = directory.resolve("module.json")
            require(it.digest == module.digest())
            references.addAll(moduleReferences(module, assigned))
        }
        PublicationPayload(files.sumOf { it.bytes }, references.toSortedSet())
    }
    graph.forEach { (name, payload) ->
        payload.references.forEach { require(it in graph) { "Unresolved Tools reference $name -> $it" } }
    }
    return graph
}

private const val TOOLS_GROUP = "com.zegreatrob.tools"

private fun Element.field(name: String) = getElementsByTagName(name).item(0).textContent

internal fun readPom(file: File): Element {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    return factory.newDocumentBuilder().parse(file).documentElement
}

internal fun pomReferences(file: File, name: String, version: String, assigned: (String) -> String?): Set<String> {
    val pom = readPom(file)
    require("${pom.field("groupId")}:${pom.field("artifactId")}" == name && pom.field("version") == version)
    val dependencies = pom.getElementsByTagName("dependency")
    return (0 until dependencies.length).mapNotNull { index ->
        val dependency = dependencies.item(index) as Element
        if (dependency.field("groupId") != TOOLS_GROUP) return@mapNotNull null
        val coordinate = "$TOOLS_GROUP:${dependency.field("artifactId")}"
        require(dependency.field("version") == assigned(coordinate)) { "Unexpected Tools dependency version in $name" }
        coordinate
    }.toSet()
}

internal fun moduleReferences(file: File, assigned: (String) -> String?) = buildSet {
    val module = JsonSlurper().parse(file) as Map<*, *>
    fun reference(value: Any?) {
        val target = value as Map<*, *>
        if (target["group"] != TOOLS_GROUP) return
        val artifact = target["module"]
        val version = requireNotNull(assigned("$TOOLS_GROUP:$artifact"))
        target["url"]?.let { require(it == "../../$artifact/$version/$artifact-$version.module") }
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
