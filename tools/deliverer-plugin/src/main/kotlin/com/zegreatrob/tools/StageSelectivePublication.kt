package com.zegreatrob.tools

import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import java.io.File
import java.util.UUID

/** Dependency notation for a managed group:artifact, using the root version outside staging. */
fun Project.publicationDependency(coordinate: String): String {
    val delivery = rootProject.extensions.findByType(com.zegreatrob.tools.deliverer.DelivererExtension::class.java)
    val assignments = delivery?.assignments?.takeIf { it.isNotEmpty() }
        ?: rootProject.extensions.findByType(DeliveryInputs::class.java)?.assignedVersions?.get().orEmpty()
    if (assignments.isEmpty()) return "$coordinate:${rootProject.version}"
    val assigned = assignments[coordinate] ?: error("Missing selective publication assignment for $coordinate")
    return "$coordinate:$assigned"
}

fun Project.stageSelectivePublication(records: File, repository: File): Map<String, String> = stagePublications(StagingPlan(records), repository)

internal class StagingFiles(
    val records: File,
    val keyring: File?,
    val inputs: List<File>,
    val versions: Map<Coordinate, String>,
    val roles: Map<Coordinate, Set<Role>>,
    val managed: Map<Coordinate, Set<Coordinate>>? = null,
) {
    fun verify(repository: File, id: Coordinate) {
        val expected = managed?.getValue(id)
        if (expected == null) {
            repository.verifyStagedPublication(id, roles.getValue(id), versions)
        } else {
            repository.verifyManagedPublication(id, roles.getValue(id), versions, expected)
        }
    }
}

internal class StagingPlan(val records: File, val keyring: File? = null) {
    fun files() = StagingFiles(records, keyring, inputs, versions, inventory.mapValues { it.value.files.keys })

    val plan = records.resolve("plan.tsv").decisions()
    val inventory = records.validatedInventories(plan)
    val versions = plan.mapValues { it.value.version }
    val inputs = (plan.values.map { it.owner.build.removePrefix(":") }.distinct() + "plan").map { records.resolve("$it.tsv") }
}

internal fun Project.stagePublications(staging: StagingPlan, repository: File): Map<String, String> {
    val plan = staging.plan
    val inventory = staging.inventory
    val local = plan.filterValues { it.owner.build == buildTreePath }
    require(local.isNotEmpty()) { "No assignments for $buildTreePath" }
    val versions = staging.versions
    inventory.filterKeys { plan.getValue(it).action == PublicationAction.RETAIN }.forEach { (id, publication) ->
        repository.verifyStagedPublication(id, publication.files.keys, versions)
    }
    val selected = inventory.filterKeys { local[it]?.action == PublicationAction.ADVANCE }
    val stage = tasks.register("stageSelectivePublication") {
        it.group = "publishing"
        it.description = "Stage advancing Maven publications in the local file repository"
        it.doLast {
            selected.forEach { (id, publication) ->
                repository.verifyStagedPublication(id, publication.files.keys, versions)
            }
        }
    }
    local.entries.groupBy { it.value.owner.project }.forEach { (path, entries) ->
        val producer = project(path)
        producer.version = entries.map { it.value.version }.distinct().single()
        val advancing = entries.filter { it.value.action == PublicationAction.ADVANCE }
        if (advancing.isNotEmpty()) {
            val scratch = repository.resolve(".selective-${UUID.randomUUID()}")
            producer.addStagingRepository(scratch)
            advancing.forEach { (coordinate, decision) ->
                val taskName = producer.guardPublication(coordinate, decision, repository, scratch, staging.files())
                stage.configure { it.dependsOn(producer.tasks.named(taskName, PublishToMavenRepository::class.java)) }
            }
        }
    }
    val assignments = versions.mapKeys { it.key.toString() }
    extensions.findByType(DeliveryInputs::class.java)?.assignedVersions?.set(assignments)
    return assignments
}

internal fun Project.addStagingRepository(repository: File) {
    pluginManager.withPlugin("maven-publish") {
        extensions.getByType(PublishingExtension::class.java).repositories.maven {
            it.name = "Selective"
            it.url = repository.toURI()
        }
    }
}

internal fun PublicationOwner.stagingTaskName() = "publish${publication.replaceFirstChar { it.uppercaseChar() }}PublicationToSelectiveRepository"

internal fun Project.guardPublication(coordinate: Coordinate, decision: Assignment, repository: File, scratch: File, staging: StagingFiles, verify: () -> Unit = {}): String {
    val taskName = decision.owner.stagingTaskName()
    tasks.withType(PublishToMavenRepository::class.java).named { it == taskName }.configureEach { task ->
        val candidate = StagedCandidate(staging, coordinate, decision.version, repository, scratch)
        task.onlyIf("Conflicting staged publication $coordinate:${decision.version}") {
            verify()
            val actual = task.publication
            val id = Coordinate(actual.groupId, actual.artifactId)
            require(task.repository.url == scratch.toURI() && id == coordinate && actual.version == decision.version) {
                "Publication no longer matches $coordinate:${decision.version} in $repository"
            }
            candidate.needsUpload(task.inputs.files.files)
        }
        task.doLast { candidate.complete(task.inputs.files.files) }
    }
    return taskName
}

private fun File.validatedInventories(plan: Map<Coordinate, Assignment>): Map<Coordinate, Publication> = plan.values.map { it.owner.build }.distinct().flatMap { build ->
    val file = resolve("${build.removePrefix(":")}.tsv")
    val inventory = parseManifest(file.readLines(), build).publications
    require(inventory.keys == plan.filterValues { it.owner.build == build }.keys) {
        "Plan and inventory disagree for $build"
    }
    inventory.forEach { (id, publication) ->
        require(publication.owner == plan.getValue(id).owner) { "Unexpected owner of $id" }
    }
    inventory.entries
}.associate { it.toPair() }
