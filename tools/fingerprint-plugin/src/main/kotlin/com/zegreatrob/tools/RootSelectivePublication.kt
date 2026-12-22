package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.FingerprintExtension
import com.zegreatrob.tools.fingerprint.toHex
import org.gradle.StartParameter
import org.gradle.api.Project
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.security.DigestOutputStream
import java.security.MessageDigest

internal fun StartParameter.deliveryKeyring() = projectProperties["selectiveDeliveryKeyring"]?.let {
    require("selectiveKeyring" !in projectProperties) { "Use only selectiveDeliveryKeyring for signed delivery and staging" }
    File(it).also { ring -> require(ring.isAbsolute) { "Expected an absolute public keyring path: $ring" } }
}

private const val STAGE = "stageSelectivePublication"
internal const val PLAN = "planSelectivePublication"

internal fun List<String>.requests(name: String) = any { it == name || it == ":$name" }

private fun StartParameter.stageBeforeTag() = taskNames.requests("release") &&
    (projectProperties["stageBeforeTag"] == "true" || deliveryPolicy() != null) &&
    "SNAPSHOT" !in projectProperties["version"].orEmpty()

fun Project.selectivePublication(previous: File, repository: File, uniformVersion: String? = null) = configureSelectivePublication(previous, repository, uniformVersion, null, null)

fun Project.selectivePublication(previous: File, repository: File, destinations: Map<String, File>) = configureSelectivePublication(previous, repository, null, destinations, null)

fun Project.selectivePublication(githubTag: String, repository: File, destinations: Map<String, File>) = configureSelectivePublication(layout.buildDirectory.file("verified/release.record").get().asFile, repository, null, destinations, githubTag)

private fun Project.configureSelectivePublication(
    previous: File,
    repository: File,
    uniformVersion: String?,
    destinations: Map<String, File>?,
    githubTag: String?,
) {
    val builds = extensions.getByType(FingerprintExtension::class.java).includedBuilds.get()
    registerPublicationPlan(builds.toList(), previous, repository, uniformVersion, destinations, githubTag)
    val stage = tasks.register(STAGE) { task ->
        task.group = "publishing"
        task.description = "Stage the planned publications from the selected builds"
        builds.forEach { task.dependsOn(gradle.includedBuild(it).task(":$STAGE")) }
    }
    val requested = gradle.startParameter.taskNames
    val release = gradle.startParameter.stageBeforeTag()
    val staging = release || requested.requests(STAGE)
    if (!staging && !requested.requests(PLAN)) return
    require(!(staging && requested.requests(PLAN))) { "Run $PLAN separately before staging or release" }
    val records = layout.buildDirectory.dir("selective").get().asFile
    val receipt = records.resolve("staging.txt")
    val roots = builds.sorted().associateWith { gradle.includedBuild(it).projectDir }
    val inputs = StagingInputs(rootDir, roots, previous, repository, uniformVersion, destinations, githubTag)
    val requestedVersion = providers.gradleProperty("version").orNull.orEmpty()
    if (release && gradle.startParameter.deliveryPolicy() != null) Files.deleteIfExists(records.resolve("delivery.tsv").toPath())
    if (staging) {
        require(receipt.isFile && records.resolve("plan.tsv").isFile) { "Missing selective publication plan. Run planSelectivePublication first." }
        val saved = receipt.readLines()
        val comparison = if (release) saved.getOrNull(2).orEmpty() else requestedVersion
        val candidate = if (release) requestedVersion else saved.getOrNull(3).orEmpty()
        require(saved == inputs.receipt(records, comparison, candidate)) { "Stale selective publication plan. Run planSelectivePublication again." }
        val keyring = gradle.startParameter.deliveryKeyring()
        if (destinations != null) previous.verifyDelivery(previous.readReleaseRecord(), destinations, repository, keyring)
        if (release) {
            gradle.startParameter.deliveryPolicy()?.let { policy ->
                configureDelivery(records, repository, requireNotNull(destinations), policy, keyring)
            }
            tasks.named { it == "release" || it == "tag" }.configureEach {
                require(version.toString() == candidate) { "Root version $version differs from planned candidate $candidate" }
                it.dependsOn(stage)
            }
        }
    } else {
        // A failed prerequisite must not leave an earlier plan eligible for staging.
        Files.deleteIfExists(receipt.toPath())
        tasks.named(PLAN, PlanSelectivePublication::class.java).configure { task ->
            task.doLast {
                records.resolve("destinations.tsv").writeText(destinations.orEmpty().entries.joinToString("\n") { "${it.key}\t${it.value.absolutePath}" })
                receipt.writeText(inputs.receipt(records, requestedVersion, task.candidate.get()).joinToString("\n"))
            }
        }
    }
}

internal fun Project.participateInStaging() {
    val parent = gradle.parent ?: return
    if (!parent.startParameter.taskNames.requests(STAGE) && !parent.startParameter.stageBeforeTag()) return
    val records = parent.startParameter.currentDir.resolve("build/selective")
    val location = records.resolve("staging.txt")
    val policy = if (parent.startParameter.stageBeforeTag()) parent.startParameter.deliveryPolicy() else null
    val receipt = if (location.isFile) location.readLines() else emptyList()
    if (!records.resolve("plan.tsv").isFile || buildTreePath.removePrefix(":") !in receipt.drop(4)) {
        if (policy != null) blockUnplannedDelivery()
        return
    }
    val repository = File(receipt.first())
    // Included roots can run before the composite script. Apply after their defaults, before children.
    afterEvaluate {
        val deliveryKeyring = parent.startParameter.deliveryKeyring()
        val keyring = deliveryKeyring ?: parent.startParameter.projectProperties["selectiveKeyring"]?.let { File(it) }
        val staging = StagingPlan(records, keyring)
        stagePublications(staging, repository)
        if (policy != null) guardDelivery(staging, repository, policy, deliveryKeyring)
        upstreamTasks(records, parent).forEach { (target, prerequisites) ->
            val (producer, stagingTask) = target
            producer.tasks.named { stagingTask == null || it == stagingTask }.configureEach { it.dependsOn(prerequisites) }
        }
    }
}

private fun Project.upstreamTasks(records: File, parent: org.gradle.api.invocation.Gradle) = records.resolve("prerequisites.txt").readLines()
    .map { it.split('\t') }
    .filter { it.first() == buildTreePath }
    .groupBy({ project(it[1]) to it.getOrNull(4) }, { parent.includedBuild(it[2].removePrefix(":")).task(it[3]) })

private class StagingInputs(
    val root: File,
    val builds: Map<String, File>,
    val previous: File,
    val repository: File,
    val uniform: String?,
    val destinations: Map<String, File>?,
    val githubTag: String?,
) {
    fun receipt(records: File, comparison: String, candidate: String): List<String> {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(listOf(builds, previous, repository, uniform, comparison, candidate, destinations?.toSortedMap(), githubTag).toString().toByteArray())
        val inputs = (builds.values + root).distinct().flatMap { it.productionFiles() }
        val recordFiles = (builds.keys + "plan").flatMap { listOf(records.resolve("$it.tsv"), previous.resolve("$it.tsv")) }
        val proof = if (destinations == null) emptyList() else listOf(previous.resolveSibling("delivery.tsv"))
        (inputs + proof + recordFiles + previous + records.resolve("release.record") + records.resolve("prerequisites.txt") + records.resolve("destinations.tsv")).distinct().sorted().forEach { file ->
            digest.update(file.absolutePath.toByteArray())
            digest.update(0)
            if (file.isFile) {
                val content = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { it.copyTo(DigestOutputStream(OutputStream.nullOutputStream(), content)) }
                digest.update(content.digest())
            }
        }
        return listOf(repository.absolutePath, digest.digest().toHex(), comparison, candidate) + builds.keys
    }

    private val ignored = setOf("build", ".gradle", ".git", ".kotlin", "node_modules")

    private val configuration = setOf("gradle", "kts", "properties", "toml", "lockfile")

    private fun File.productionFiles(): List<File> {
        fun File.inSources() = relativeTo(this@productionFiles).invariantSeparatorsPath.let { "/src/" in "/$it/" }
        return walkTopDown()
            .onEnter { directory ->
                directory == this || (
                    directory != repository && directory != previous && directory !in builds.values &&
                        !Files.isSymbolicLink(directory.toPath()) && (directory.name !in ignored || directory.inSources())
                    )
            }
            .filter { it.isFile && (it.extension in configuration || it.inSources()) }
            .toList()
    }
}
