package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.toHex
import java.io.File
import java.security.MessageDigest

internal data class PublicationPlan(val assignments: Map<Coordinate, Assignment>, val prerequisites: List<String>)

internal fun planFromInventories(
    inputs: Map<String, File>,
    baseline: File,
    uniformVersion: String?,
    next: String,
    repository: File,
    destinations: Map<String, File>? = null,
    keyring: File? = null,
): PublicationPlan {
    val record = if (baseline.isFile) baseline.readReleaseRecord() else null
    if (destinations != null) baseline.verifyDelivery(requireNotNull(record) { "Expected a release record" }, destinations, repository, keyring)
    if (record != null) {
        require(uniformVersion == null) { "A release record already supplies assignments" }
        require(next != record.candidate) { "Expected a fresh candidate version" }
        require(record.inventories.keys == inputs.keys) { "Release record build selection mismatch" }
    }
    val publications = compareBuilds(inputs, baseline, record)
    val previous = record?.assignments?.mapValues { it.value.version } ?: baseline.previousVersions(uniformVersion, publications)
    val candidates = publicationCandidates(publications, inputs)
    val plan = planPublications(candidates, previous, next)
    repository.checkDestinations(plan, publications)
    val advancing = plan.filterValues { it.action == PublicationAction.ADVANCE }
    val prerequisites = advancing.flatMap { (id, decision) ->
        val owner = decision.owner
        val candidate = candidates.getValue(id)
        val buildInputs = candidates.upstreamPublications(owner.build, candidate.dependencies, advancing)
        candidates.upstreamPublications(owner.build, candidate.references, advancing).map { upstream ->
            // A constraint needs the assigned version during the build and the upload only at staging.
            val stagingOnly = if (upstream in buildInputs) "" else "\t${owner.stagingTaskName()}"
            "${owner.build}\t${owner.project}\t${upstream.build}\t${upstream.project}:${upstream.stagingTaskName()}$stagingOnly"
        }
    }
    return PublicationPlan(plan, prerequisites.distinct().sorted())
}

// A module can redirect resolution to a target publication. Wait for the reachable
// uploads, leaving unrelated producers (such as an umbrella BOM) free to depend on us.
private fun Map<Coordinate, Candidate>.upstreamPublications(
    consumer: String,
    references: Set<Coordinate>,
    advancing: Map<Coordinate, Assignment>,
): Set<PublicationOwner> {
    return buildSet {
        fun visit(target: Coordinate, build: String) {
            val owner = advancing[target]?.owner ?: return
            if (owner.build == build && add(owner)) {
                getValue(target).references.forEach { visit(it, build) }
            }
        }
        references.forEach { target ->
            val build = getValue(target).owner.build
            if (build != consumer) visit(target, build)
        }
    }
}

private data class ComparedPublication(val publication: Publication, val changedFiles: Set<Role>)

private fun compareBuilds(inputs: Map<String, File>, baseline: File, record: ReleaseRecord?): Map<Coordinate, ComparedPublication> = buildMap {
    for ((name, file) in inputs) {
        val previous = baseline.resolve("$name.tsv")
        val before = record?.inventories?.getValue(name) ?: previous.previousManifest(name)
        val after = parseManifest(file.readLines(), "candidate $name")
        require(after.publications.isNotEmpty() && before.publications.keys == after.publications.keys) { "Inventory changed in $name" }
        for (finding in compareManifests(before, after)) {
            val publication = after.publications.getValue(finding.key)
            require(publication.owner.build == ":$name") { "Unexpected build in $name" }
            if (record != null) require(publication.owner == before.publications.getValue(finding.key).owner) { "Producer mismatch for ${finding.key}" }
            require(finding.key !in this) { "Overlapping inventories at ${finding.key}" }
            put(finding.key, ComparedPublication(publication, finding.differences.keys))
        }
    }
}

private fun File.previousManifest(name: String): Manifest {
    require(isFile) { "Missing comparison inventory for $name: $this" }
    return parseManifest(readLines(), "previous $name")
}

private fun publicationCandidates(
    publications: Map<Coordinate, ComparedPublication>,
    inputs: Map<String, File>,
): Map<Coordinate, Candidate> {
    val versions = publications.mapValues { it.value.publication.version }
    return publications.mapValues { (id, comparison) ->
        val (publication, changedFiles) = comparison
        val owner = publication.owner
        val root = inputs.getValue(owner.build.removePrefix(":")).parentFile.parentFile
        val project = root.resolve(owner.project.removePrefix(":").replace(':', '/'))
        val directory = project.resolve("build/publications/${owner.publication}")
        val references = publication.references(id, directory, versions)
        Candidate(owner, references.all, changedFiles, references.dependencies)
    }
}

private fun File.previousVersions(uniformVersion: String?, publications: Map<Coordinate, ComparedPublication>): Map<Coordinate, String> {
    val prior = resolve("plan.tsv")
    if (uniformVersion == null) return prior.decisions().mapValues { it.value.version }
    require(!prior.exists() && publications.values.all { it.publication.version == uniformVersion }) { "Expected a uniform release at $uniformVersion" }
    return publications.mapValues { uniformVersion }
}

private fun File.checkDestinations(plan: Map<Coordinate, Assignment>, publications: Map<Coordinate, ComparedPublication>) {
    plan.forEach { (id, assignment) ->
        val version = assignment.version
        val directory = mavenDirectory(id, version)
        when (assignment.action) {
            PublicationAction.RETAIN -> publications.getValue(id).publication.files.keys.forEach { directory.requireArtifact(id, version, it) }
            PublicationAction.ADVANCE -> require(!directory.exists()) { "Already staged $id:$version" }
        }
    }
}

internal fun File.mavenDirectory(id: Coordinate, version: String) = resolve("${id.group.replace('.', '/')}/${id.artifact}/$version")

internal fun File.artifact(id: Coordinate, version: String, role: Role): File {
    val suffix = role.classifier.takeIf { it.isNotEmpty() }?.let { "-$it" }.orEmpty()
    return resolve("${id.artifact}-$version$suffix.${role.extension}")
}

internal fun File.requireArtifact(id: Coordinate, version: String, role: Role): File {
    val artifact = artifact(id, version, role)
    require(artifact.isFile) { "Missing artifact $artifact" }
    return artifact
}

internal fun File.checkedDescriptor(evidence: Evidence): File {
    require(MessageDigest.getInstance("SHA-256").digest(readBytes()).toHex() == evidence.digest) { "Descriptor mismatch: $this" }
    return this
}
