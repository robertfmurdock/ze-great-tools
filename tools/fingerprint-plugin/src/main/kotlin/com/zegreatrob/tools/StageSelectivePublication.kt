package com.zegreatrob.tools

import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import java.io.File

fun Project.stageSelectivePublication(records: File, repository: File): Map<String, String> {
    val plan = records.resolve("plan.tsv").decisions()
    val local = plan.filterValues { it.owner.first() == buildTreePath }
    require(local.isNotEmpty()) { "No assignments for $buildTreePath" }
    val inventory = records.validatedInventories(plan)
    val versions = inventory.keys.associateWith { plan.getValue(it.toString()).version }
    inventory.filterKeys { !plan.getValue(it.toString()).advance }.forEach { (id, publication) ->
        repository.verifyStagedPublication(id, publication.files.keys, versions)
    }
    val selected = inventory.filterKeys { local[it.toString()]?.advance == true }
    val stage = tasks.register("stageSelectivePublication") {
        it.group = "publishing"
        it.description = "Stage advancing Maven publications in the local file repository"
        it.doLast {
            selected.forEach { (id, publication) ->
                repository.verifyStagedPublication(id, publication.files.keys, versions)
            }
        }
    }
    local.entries.groupBy { it.value.owner[1] }.forEach { (path, entries) ->
        val producer = project(path)
        producer.version = entries.map { it.value.version }.distinct().single()
        val advancing = entries.filter { it.value.advance }
        if (advancing.isNotEmpty()) {
            producer.addStagingRepository(repository)
            advancing.forEach { (coordinate, decision) ->
                val taskName = producer.guardPublication(coordinate, decision, repository)
                stage.configure { it.dependsOn(producer.tasks.named(taskName, PublishToMavenRepository::class.java)) }
            }
        }
    }
    return plan.mapValues { it.value.version }
}

private fun Project.addStagingRepository(repository: File) {
    pluginManager.withPlugin("maven-publish") {
        extensions.getByType(PublishingExtension::class.java).repositories.maven {
            it.name = "Selective"
            it.url = repository.toURI()
        }
    }
}

private fun Project.guardPublication(coordinate: String, decision: Assignment, repository: File): String {
    val publication = decision.owner.last().replaceFirstChar { it.uppercaseChar() }
    val taskName = "publish${publication}PublicationToSelectiveRepository"
    tasks.withType(PublishToMavenRepository::class.java).named { it == taskName }.configureEach { task ->
        task.doFirst {
            val actual = task.publication
            val id = Coordinate(actual.groupId, actual.artifactId)
            require(task.repository.url == repository.toURI() && id.toString() == coordinate && actual.version == decision.version) {
                "Publication no longer matches $coordinate:${decision.version} in $repository"
            }
            require(!repository.mavenDirectory(id, actual.version).exists()) { "Already staged $coordinate:${actual.version}" }
        }
    }
    return taskName
}

private fun File.validatedInventories(plan: Map<String, Assignment>): Map<Coordinate, Publication> = plan.values.map { it.owner.first() }.distinct().flatMap { build ->
    val file = resolve("${build.removePrefix(":")}.tsv")
    val inventory = parseManifest(file.readLines(), build).publications
    require(inventory.keys.map { it.toString() }.toSet() == plan.filterValues { it.owner.first() == build }.keys) {
        "Plan and inventory disagree for $build"
    }
    inventory.forEach { (id, publication) ->
        require(publication.owner == plan.getValue(id.toString()).owner) { "Unexpected owner of $id" }
    }
    inventory.entries
}.associate { it.toPair() }
