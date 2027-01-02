package com.zegreatrob.tools.deliverer

import com.zegreatrob.tools.Assignment
import com.zegreatrob.tools.Coordinate
import com.zegreatrob.tools.PublicationAction
import com.zegreatrob.tools.PublicationOwner
import com.zegreatrob.tools.Role
import com.zegreatrob.tools.StagingFiles
import com.zegreatrob.tools.addStagingRepository
import com.zegreatrob.tools.fileDigest
import com.zegreatrob.tools.guardPublication
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import java.util.UUID

private class Producer(val project: Project, val publication: MavenPublication) {
    val id = Coordinate(publication.groupId, publication.artifactId)
    val owner = PublicationOwner(project.rootProject.buildTreePath, project.path, publication.name)
    fun roles() = publication.artifacts.map { Role(it.extension, it.classifier.orEmpty()) }.toSet() + Role("pom", "")
}

internal fun Project.stageMaven(extension: DelivererExtension, sources: List<Project>) {
    val producers = sources.flatMap { project ->
        project.extensions.getByType(PublishingExtension::class.java).publications.withType(MavenPublication::class.java).map { Producer(project, it) }
    }
    val ids = producers.associate { it.id.toString() to it.id }
    require(ids.size == producers.size) { "Duplicate Maven publication" }
    if (extension.references.isEmpty()) ids.keys.forEach { extension.publication(it) }
    require(ids.keys == extension.references.keys) { "Maven inventory differs from selected publications" }
    extension.candidateVersion.finalizeValue()
    extension.repository.finalizeValue()
    val evidence = listOfNotNull(extension.before.orNull?.asFile, extension.previous.orNull?.asFile, extension.comparison.orNull?.asFile)
    val hashes = evidence.associateWith { it.fileDigest() }
    val selections = plan(
        extension.references.toSortedMap(),
        extension.candidateVersion.get(),
        extension.identity,
        extension.previous.orNull?.asFile?.readLines().orEmpty(),
        comparisonRows(extension.identity, extension.before.orNull?.asFile, extension.comparison.orNull?.asFile),
    )
    extension.assignments = selections.mapValues { it.value.version }
    val destination = extension.repository.get().asFile
    val preview = tasks.named("previewDelivery", PreviewDelivery::class.java)
    val output = preview.flatMap { it.output }
    val staging = StagingFiles(
        layout.buildDirectory.dir("deliverer").get().asFile,
        null,
        listOf(layout.buildDirectory.file("deliverer/plan.tsv").get().asFile) + evidence,
        selections.mapKeys { ids.getValue(it.key) }.mapValues { it.value.version },
        producers.associate { it.id to it.roles() },
        extension.references.mapKeys { ids.getValue(it.key) }.mapValues { (_, targets) -> targets.map(ids::getValue).toSet() },
    )
    val expected = selections.renderPlan()
    val retained = selections.filterValues { !it.advance }.keys.map(ids::getValue)
    fun verifyPlan() {
        require(staging.inputs.first().readText() == expected && hashes.all { (file, hash) -> file.fileDigest() == hash }) {
            "Delivery plan changed after configuration"
        }
        retained.forEach { staging.verify(destination, it) }
    }
    val verify = tasks.register("verifyDeliveryPlan") { task ->
        task.group = "verification"
        task.description = "Check the preview and retained Maven files before staging"
        task.inputs.file(output)
        task.doLast { verifyPlan() }
    }
    val stage = tasks.register("stageDelivery") { task ->
        task.group = "publishing"
        task.description = "Stage advancing Maven publications and verify retained files"
        task.dependsOn(verify)
        task.doLast { staging.versions.keys.forEach { staging.verify(destination, it) } }
    }
    producers.groupBy { it.project }.forEach { (project, publications) ->
        publications.forEach { it.publication.version = staging.versions.getValue(it.id) }
        val advancing = publications.filter { selections.getValue(it.id.toString()).advance }
        if (advancing.isNotEmpty()) {
            val scratch = destination.resolve(".selective-${UUID.randomUUID()}")
            project.addStagingRepository(scratch)
            advancing.forEach { producer ->
                val choice = selections.getValue(producer.id.toString())
                val decision = Assignment(producer.owner, choice.version, PublicationAction.ADVANCE, choice.reason)
                val name = project.guardPublication(producer.id, decision, destination, scratch, staging, ::verifyPlan)
                val upload = project.tasks.named(name, PublishToMavenRepository::class.java)
                upload.configure { task ->
                    task.dependsOn(verify)
                }
                stage.configure { it.dependsOn(upload) }
            }
        }
    }
}
