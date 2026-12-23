package com.zegreatrob.tools

import org.gradle.StartParameter
import org.gradle.api.Project
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files

internal data class CentralDelivery(val profile: String, val journal: File, val port: Int?, val portal: Int? = null) {
    init {
        require(profile.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]*")) && journal.isAbsolute)
    }

    fun deliver(record: File, repository: File, snapshot: File, keyring: File) {
        val release = record.readReleaseRecord()
        val attempt = journal.resolve(release.candidate)
        val stage = attempt.resolve("stage")
        val files = release.payloads(repository)
        val frozen = identity(record, keyring, repository, files)
        files.keys.forEach { keyring.verifiedSigner(repository.resolve(it)) }
        journal.mkdirs()
        check(attempt.mkdir()) { "Existing Central attempt at $attempt. Inspect before resuming." }
        files.keys.withSignatures().forEach { path -> repository.resolve(path).copyTo(stage.resolve(path)) }
        record.copyTo(attempt.resolve("release.record"))
        attempt.resolve("manifest").save(frozen)
        resume(release.candidate, record, repository, snapshot, keyring)
    }

    fun resume(candidate: String, record: File, repository: File, snapshot: File, keyring: File) {
        require(candidate.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]*")))
        val attempt = journal.resolve(candidate)
        Files.deleteIfExists(record.resolveSibling("delivery.tsv").toPath())
        RandomAccessFile(attempt.resolve("lock"), "rw").use { lock ->
            checkNotNull(lock.channel.tryLock()) { "Central attempt already running at $attempt" }
            val saved = attempt.resolve("release.record")
            if (portal != null) require(saved.fileDigest() == record.fileDigest()) { "Portal plan differs from saved Central attempt at $attempt" }
            val release = saved.readReleaseRecord()
            require(release.candidate == candidate)
            if (portal == null) release.validateDestinations(repository, mapOf("central" to snapshot))
            val stage = attempt.resolve("stage")
            val files = release.payloads(stage)
            check(attempt.resolve("manifest").readText() == identity(saved, keyring, stage, files)) { "Changed Central attempt $attempt" }
            val service = CentralService(port)
            submitGroups(service, files, attempt, stage)
            val paths = files.keys.withSignatures()
            val fresh = Files.createTempDirectory(attempt.toPath(), "public").toFile()
            try {
                service.downloadSnapshot(paths, fresh)
                if (portal == null) {
                    saved.recordDelivery(stage, mapOf("central" to fresh), keyring)
                } else {
                    files.keys.forEach { fresh.checkDelivery(it, stage.resolve(it).fileDigest(), "central for $it", keyring) }
                }
                paths.forEach { path ->
                    stage.restore(path, repository)
                    fresh.restore(path, snapshot)
                }
                saved.copyTo(record, overwrite = true)
                if (portal == null) record.resolveSibling("delivery.tsv").save(saved.resolveSibling("delivery.tsv").readText())
            } finally {
                fresh.deleteRecursively()
            }
        }
    }

    private fun submitGroups(service: CentralService, files: Map<String, Assignment>, attempt: File, stage: File) {
        val advances = files.filterValues { it.action == PublicationAction.ADVANCE }
        advances.keys.groupBy { advances.getValue(it).owner.build }.toSortedMap().entries.forEachIndexed { index, (build, paths) ->
            val directory = attempt.resolve("group-$index")
            try {
                CentralGroup(directory, service).submit(profile, stage, paths.sorted())
            } catch (failure: Exception) {
                val recovery = if (portal == null) "resumeSelectiveCentral" else RESUME_PORTAL
                throw IllegalStateException("Inspect Central $build at $directory before $recovery: ${failure.message}", failure)
            }
        }
    }

    private fun CentralService.downloadSnapshot(paths: List<String>, fresh: File) {
        paths.forEach { path ->
            val file = fresh.resolve(path)
            file.parentFile.mkdirs()
            file.writeBytes(download(path))
        }
    }

    private fun identity(record: File, keyring: File, stage: File, files: Map<String, Assignment>) = buildString {
        appendLine("$profile $port ${portal?.let { "portal=$it " }.orEmpty()}${record.fileDigest()} ${keyring.fileDigest()}")
        files.keys.withSignatures().forEach { appendLine("$it ${stage.resolve(it).fileDigest()}") }
    }

    private fun Set<String>.withSignatures() = sorted().flatMap { listOf(it, "$it.asc") }

    private fun File.restore(path: String, target: File) {
        val destination = target.resolve(path)
        require(destination.canonicalFile == target.canonicalFile.resolve(path))
        if (!destination.exists()) {
            resolve(path).copyTo(destination)
        } else {
            require(destination.fileDigest() == resolve(path).fileDigest()) { "Conflicting file $destination" }
        }
    }
}

internal fun ReleaseRecord.payloads(repository: File) = buildMap {
    inventories.values.forEach { inventory ->
        inventory.publications.forEach { (id, publication) ->
            val assignment = assignments.getValue(id)
            val version = assignment.version
            publication.files.keys.forEach { role ->
                val file = repository.mavenDirectory(id, version).requireArtifact(id, version, role)
                val path = file.relativeTo(repository).invariantSeparatorsPath
                require(path.split('/').all { it.matches(Regex("[A-Za-z0-9_][A-Za-z0-9_.+-]*")) })
                require(put(path, assignment) == null)
            }
        }
    }
}

internal fun StartParameter.centralDelivery(): CentralDelivery? {
    val portal = projectProperties["selectivePortalTestPort"]?.toInt()
    if (portal != null) require("selectiveCentralTestPort" in projectProperties && portal in 1..65535)
    if (projectProperties.keys.none { it.startsWith("selectiveCentral") }) return null
    return CentralDelivery(
        projectProperties.getValue("selectiveCentralProfile"),
        File(projectProperties.getValue("selectiveCentralJournal")),
        projectProperties["selectiveCentralTestPort"]?.toInt(),
        portal,
    )
}

internal fun Project.configureCentral(central: CentralDelivery, records: File, repository: File, destinations: Map<String, File>, ring: File, policy: String, verifyPlan: () -> Unit) {
    val record = records.resolve("release.record")
    val snapshot = destinations.getValue("central")
    val plan = record.readReleaseRecord()
    plan.validateDestinations(repository, destinations)
    val resume = gradle.startParameter.taskNames.requests(RESUME_PORTAL)
    val ringDigest = ring.fileDigest()
    val release = providers.provider { tasks.named("release").get() }
    val delivery = tasks.register("deliverSelectiveCentral") { task ->
        task.group = "publishing"
        task.description = "Submit approved signed Maven advances and verify public Central files"
        if (!resume) task.dependsOn(release)
        task.onlyIf { policy == "approved" && (resume || release.get().completedRelease()) }
        task.doLast {
            verifyPlan()
            require(ring.fileDigest() == ringDigest) { "Changed Central keyring" }
            if (resume) central.resume(plan.candidate, record, repository, snapshot, ring) else central.deliver(record, repository, snapshot, ring)
        }
    }
    val completion = if (central.portal == null) {
        delivery
    } else {
        tasks.register(if (resume) RESUME_PORTAL else "verifySelectivePortal") { task ->
            task.group = "publishing"
            task.description = "Reconcile selected Portal projects and verify signed delivery"
            task.dependsOn(delivery)
            task.onlyIf { delivery.get().completedRelease() }
            val groups = plan.assignments.portalGroups(central)
            groups.forEach { group ->
                task.dependsOn(gradle.includedBuild(group.target.build.removePrefix(":")).task(group.target.project.removeSuffix(":") + ":publishPlugins"))
            }
            task.doLast { record.verifyPortal(groups, repository, destinations, ring) }
        }
    }
    if (resume) return
    afterEvaluate {
        val task = release.get()
        val remaining = task.finalizedBy.getDependencies(task).filterNot { it.name == "publish" || it.name.endsWith("SonatypeStagingRepository") }
        task.setFinalizedBy(remaining + completion)
    }
    tasks.named { it in setOf("githubRelease", "validateGithubReleaseAssets", "githubReleaseUpload", "githubReleasePublish") }.configureEach { task ->
        task.dependsOn(completion)
        task.onlyIf { completion.get().completedRelease() }
    }
}
