package com.zegreatrob.tools

import com.zegreatrob.tools.archive.internal.assignedPom
import groovy.json.JsonSlurper
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

internal data class PublicationReferences(val all: Set<Coordinate>, val dependencies: Set<Coordinate>)

internal fun Publication.references(id: Coordinate, directory: File, versions: Map<Coordinate, String>): PublicationReferences {
    val pom = directory.resolve("pom-default.xml").checkedDescriptor(files.getValue(Role("pom", "")))
    val module = files[Role("module", "")]?.let { directory.resolve("module.json").checkedDescriptor(it) }
    return references(id, pom, module, versions)
}

fun File.verifyStagedPublication(id: Coordinate, roles: Set<Role>, versions: Map<Coordinate, String>) {
    val version = versions.getValue(id)
    val directory = mavenDirectory(id, version)
    val files = roles.associateWith { directory.requireArtifact(id, version, it) }
    references(id, files.getValue(Role("pom", "")), files[Role("module", "")], versions)
}

internal fun File.verifyManagedPublication(id: Coordinate, roles: Set<Role>, versions: Map<Coordinate, String>, expected: Set<Coordinate>) {
    val version = versions.getValue(id)
    val directory = mavenDirectory(id, version)
    val files = roles.associateWith { directory.requireArtifact(id, version, it) }
    val pom = files.getValue(Role("pom", ""))
    pom.assignedPom(id.toString(), version)
    val scoped = versions.filterKeys { it == id || it in expected }
    val module = directory.artifact(id, version, Role("module", "")).takeIf { it.isFile }
    if (module != null) {
        val component = (JsonSlurper().parse(module) as Map<*, *>)["component"] as Map<*, *>
        require(component["group"] == id.group && component["module"] == id.artifact && component["version"] == version) { "Wrong module for $id:$version" }
    }
    require(references(id, pom, module, scoped).all == expected) { "Managed references differ for $id" }
}

private fun references(id: Coordinate, pom: File, module: File?, versions: Map<Coordinate, String>): PublicationReferences {
    val all = mutableSetOf<Coordinate>()
    val dependencies = mutableSetOf<Coordinate>()
    fun reference(group: String, artifact: String, version: String?, constraint: Boolean) {
        val target = Coordinate(group, artifact)
        val expected = versions[target] ?: return
        require(version == expected) { "$id references $target:$version, expected $expected" }
        if (target == id) return
        all.add(target)
        if (!constraint) dependencies.add(target)
    }
    pom.pomReferences(::reference)
    module?.moduleReferences(::reference)
    return PublicationReferences(all, dependencies)
}

private fun File.pomReferences(reference: (String, String, String?, Boolean) -> Unit) {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    val dependencies = factory.newDocumentBuilder().parse(this).getElementsByTagName("dependency")
    for (index in 0 until dependencies.length) {
        val dependency = dependencies.item(index) as Element
        fun field(key: String) = dependency.getElementsByTagName(key).item(0)?.textContent
        val constraint = dependency.parentNode.parentNode.nodeName == "dependencyManagement" && field("scope")?.trim() != "import"
        reference(requireNotNull(field("groupId")), requireNotNull(field("artifactId")), field("version"), constraint)
    }
}

private fun File.moduleReferences(reference: (String, String, String?, Boolean) -> Unit) {
    fun read(value: Any?, constraint: Boolean = false) {
        val target = value as Map<*, *>
        val version = target["version"]
        val fixed = if (version is Map<*, *>) version["requires"] else version
        reference(target["group"] as String, target["module"] as String, fixed as String?, constraint)
    }
    val metadata = JsonSlurper().parse(this) as Map<*, *>
    read(metadata["component"])
    for (variant in metadata["variants"] as List<*>) {
        variant as Map<*, *>
        variant["available-at"]?.let { read(it) }
        (variant["dependencies"] as List<*>?)?.forEach { read(it) }
        (variant["dependencyConstraints"] as List<*>?)?.forEach { read(it, constraint = true) }
    }
}

internal fun File.markerMismatch(staged: File, label: String): String {
    val expected = staged.markerTarget()
    val observed = markerTarget()
    return when {
        expected == null || observed == null -> "Marker bytes differ at $label (cannot identify a single dependency)"
        observed != expected -> "Marker target differs at $label ($observed, expected $expected)"
        else -> "Marker metadata differs at $label (same declared target $expected)"
    }
}

internal fun File.markerTarget(): String? = runCatching {
    buildList {
        pomReferences { group, artifact, version, constraint ->
            require(!constraint && version != null)
            add("$group:$artifact:$version")
        }
    }.singleOrNull()
}.getOrNull()
