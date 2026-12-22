package com.zegreatrob.tools

import groovy.json.JsonSlurper
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

internal fun Publication.references(id: Coordinate, directory: File, versions: Map<Coordinate, String>): Set<Coordinate> {
    val pom = directory.resolve("pom-default.xml").checkedDescriptor(files.getValue(Role("pom", "")))
    val module = files[Role("module", "")]?.let { directory.resolve("module.json").checkedDescriptor(it) }
    return references(id, pom, module, versions)
}

internal fun File.verifyStagedPublication(id: Coordinate, roles: Set<Role>, versions: Map<Coordinate, String>) {
    val version = versions.getValue(id)
    val directory = mavenDirectory(id, version)
    val files = roles.associateWith { directory.requireArtifact(id, version, it) }
    references(id, files.getValue(Role("pom", "")), files[Role("module", "")], versions)
}

private fun references(id: Coordinate, pom: File, module: File?, versions: Map<Coordinate, String>): Set<Coordinate> = buildSet {
    fun reference(group: String, artifact: String, version: String?) {
        val target = Coordinate(group, artifact)
        val expected = versions[target] ?: return
        require(version == expected) { "$id references $target:$version, expected $expected" }
        if (target != id) add(target)
    }
    pom.pomReferences(::reference)
    module?.moduleReferences(::reference)
}

private fun File.pomReferences(reference: (String, String, String?) -> Unit) {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    val dependencies = factory.newDocumentBuilder().parse(this).getElementsByTagName("dependency")
    for (index in 0 until dependencies.length) {
        val dependency = dependencies.item(index) as Element
        fun field(key: String) = dependency.getElementsByTagName(key).item(0)?.textContent
        reference(requireNotNull(field("groupId")), requireNotNull(field("artifactId")), field("version"))
    }
}

private fun File.moduleReferences(reference: (String, String, String?) -> Unit) {
    fun read(value: Any?) {
        val target = value as Map<*, *>
        val version = target["version"]
        val fixed = if (version is Map<*, *>) version["requires"] else version
        reference(target["group"] as String, target["module"] as String, fixed as String?)
    }
    val metadata = JsonSlurper().parse(this) as Map<*, *>
    read(metadata["component"])
    for (variant in metadata["variants"] as List<*>) {
        variant as Map<*, *>
        variant["available-at"]?.let(::read)
        (variant["dependencies"] as List<*>?)?.forEach(::read)
        (variant["dependencyConstraints"] as List<*>?)?.forEach(::read)
    }
}
