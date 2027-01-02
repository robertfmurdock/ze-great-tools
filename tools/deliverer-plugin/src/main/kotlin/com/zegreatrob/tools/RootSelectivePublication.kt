package com.zegreatrob.tools

import com.zegreatrob.tools.archive.CoordinatedApproval
import com.zegreatrob.tools.archive.GitHubComparison
import org.gradle.StartParameter
import org.gradle.api.Incubating
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.security.DigestOutputStream
import java.security.MessageDigest

internal fun StartParameter.deliveryKeyring() = projectProperties["selectiveDeliveryKeyring"]?.let {
    require("selectiveKeyring" !in projectProperties) { "Use only selectiveDeliveryKeyring for signed delivery and staging" }
    File(it).also { ring -> require(ring.isAbsolute) { "Expected an absolute public keyring path: $ring" } }
}

private const val STRICT_SECTION = ":strict"

private fun List<String>.strictSection() = drop(4).dropWhile { it != STRICT_SECTION }

private const val STRICT_INPUTS = "strictSelectiveInputs"

private fun StartParameter.strictSelectiveInputs() = projectProperties[STRICT_INPUTS]?.toBooleanStrict() ?: true

private const val STAGE = "stageSelectivePublication"
private const val PREPARE_DELIVERY = "prepareSelectiveDelivery"
internal const val PLAN = "planSelectivePublication"

internal fun List<String>.requests(name: String) = any { it == name || it == ":$name" }

internal const val RESUME_PORTAL = "resumeSelectivePortal"

private fun StartParameter.stageBeforeTag() = (taskNames.requests("release") || taskNames.requests(RESUME_PORTAL)) &&
    (projectProperties["stageBeforeTag"] == "true" || deliveryPolicy() != null) &&
    "SNAPSHOT" !in projectProperties["version"].orEmpty()

/**
 * Plan and stage all Maven producers against one immutable publications.zip. Supply the
 * same comparison through Tagger approval, with release.record and the signed repository
 * verified against live registries in its directory. A reviewed uniform report digest
 * applies only to coordinates retained from that exact pre-archive release.
 */
@Incubating
fun Project.selectivePublication(producers: Set<String>, github: Provider<GitHubComparison>, uniformManifestSha256: String? = null) {
    val requested = gradle.startParameter.taskNames
    val records = layout.buildDirectory.dir("selective").get().asFile
    if (requested.requests(PLAN) || requested.requests(STAGE)) {
        Files.deleteIfExists(records.resolve("github-stage").toPath())
        if (requested.requests(PLAN)) Files.deleteIfExists(records.resolve("staging.txt").toPath())
        require(requested.size == 1 || (requested.size == 2 && requested.requests(PLAN) && requested.last().startsWith("--candidate="))) {
            "Run $PLAN and $STAGE separately"
        }
        require(gradle.startParameter.excludedTaskNames.isEmpty()) { "Coordinated planning and staging require all producer tasks" }
        val comparison = github.get()
        val previous = comparison.directory.resolve("release.record")
        val approval = CoordinatedApproval(comparison, producers, uniformManifestSha256, records)
        configureSelectivePublication(previous, comparison.directory.resolve("repository"), null, null, null, producers = producers, approval = approval)
    } else {
        listOf(PLAN, STAGE).forEach { name ->
            tasks.register(name) { task ->
                task.group = "publishing"
                task.doFirst { error("Run $name explicitly and separately") }
            }
        }
    }
    guardCoordinatedTag(producers, github, uniformManifestSha256, records)
}

private fun Project.guardCoordinatedTag(producers: Set<String>, github: Provider<GitHubComparison>, uniformManifestSha256: String?, records: File) {
    val consumers = setOf("release", "githubRelease", "githubReleaseUpload", "githubReleasePublish")
    gradle.taskGraph.whenReady { graph ->
        val tasks = graph.allTasks.filter { it.project == this && it.enabled }
        val tag = tasks.singleOrNull { it.name == "tag" }
        val releases = tasks.filter { it.name in consumers }
        if (tag == null) {
            require(releases.isEmpty()) { "Coordinated release requires a verified tag" }
            return@whenReady
        }
        fun binding(name: String) = tag.takeIf { it.hasProperty(name) }?.property(name)
        val working = binding("workingDirectory") as? DirectoryProperty
        val tagVersion = binding("versionProperty") as? Property<*>
        working?.finalizeValue()
        tagVersion?.finalizeValue()
        val candidate = tagVersion?.orNull
        require(candidate is String && working?.orNull?.asFile?.canonicalFile == rootDir.canonicalFile) {
            "Coordinated publication requires Tagger in the planned working directory"
        }
        require(candidate == version.toString()) { "Tagger version $candidate differs from project version $version" }
        if ("SNAPSHOT" in candidate) return@whenReady
        val comparison = github.get()
        val roots = producers.sorted().associateWith { gradle.includedBuild(it).projectDir }
        val inputs = StagingInputs(rootDir, roots, comparison.directory.resolve("release.record"), comparison.directory.resolve("repository"), coordinated = true)
        val receipt = records.resolve("staging.txt")
        require(receipt.isFile) { "Run $PLAN and $STAGE before tagging $candidate" }
        val saved = receipt.readLines()
        val extra = saved.strictSection()
        require(extra.isEmpty() || gradle.startParameter.strictSelectiveInputs()) {
            "Use the same strictSelectiveInputs setting or run planSelectivePublication again."
        }
        fun verifyPlan() {
            if (extra.isNotEmpty()) verifySelectiveInputs(extra.drop(1), selectiveInputs(producers))
            require(saved.size >= 4 && saved == inputs.receipt(records, saved[2], candidate, extra)) {
                "Stale selective publication plan. Run planSelectivePublication again."
            }
        }
        verifyPlan()
        val approval = CoordinatedApproval(comparison, producers, uniformManifestSha256, records)
        tag.doFirst {
            verifyPlan()
            approval.approve(candidate)
        }
        tag.doLast { approval.verifyTag(candidate, requireNotNull(inputs.revision)) }
        releases.forEach { release ->
            release.doFirst { check(tag.completedRelease()) { "Coordinated release requires a verified tag" } }
        }
    }
}

fun Project.selectivePublication(previous: File, repository: File, uniformVersion: String? = null) = configureSelectivePublication(previous, repository, uniformVersion, null, null)

fun Project.selectivePublication(previous: File, repository: File, destinations: Map<String, File>) = configureSelectivePublication(previous, repository, null, destinations, null)

fun Project.selectivePublication(githubTag: String, repository: File, destinations: Map<String, File>) = configureSelectivePublication(layout.buildDirectory.file("verified/release.record").get().asFile, repository, null, destinations, githubTag)

fun Project.selectivePublication(githubTag: String, repository: File, destinations: Map<String, File>, protectedStorage: File) = configureSelectivePublication(layout.buildDirectory.file("verified/release.record").get().asFile, repository, null, destinations, githubTag, protectedStorage)

private fun Project.configureSelectivePublication(
    previous: File,
    repository: File,
    uniformVersion: String?,
    destinations: Map<String, File>?,
    githubTag: String?,
    storage: File? = null,
    producers: Set<String>? = null,
    approval: CoordinatedApproval? = null,
) {
    val builds = producers ?: extensions.getByType(DeliveryInputs::class.java).includedBuilds.get()
    registerPublicationPlan(builds.toList(), previous, repository, uniformVersion, destinations, githubTag)
    val stage = tasks.register(STAGE) { task ->
        task.group = "publishing"
        task.description = "Stage the planned publications from the selected builds"
        builds.forEach { task.dependsOn(gradle.includedBuild(it).task(":$STAGE")) }
    }
    val requested = gradle.startParameter.taskNames
    val central = gradle.startParameter.centralDelivery()
    val resumePortal = requested.requests(RESUME_PORTAL)
    if (resumePortal) require(requested.size == 1 && central?.portal != null && gradle.startParameter.deliveryPolicy() == "approved" && gradle.startParameter.stageBeforeTag())
    if (central != null && requested.requests("release") && "SNAPSHOT" !in version.toString()) {
        require(requested.size == 1 && gradle.startParameter.deliveryPolicy() != null) { "Run release alone with selectiveDelivery=approved or paused" }
    }
    if (requested.requests("resumeSelectiveCentral")) {
        require(requested.size == 1 && central != null && destinations?.keys == setOf("central"))
        require(gradle.startParameter.deliveryPolicy() == "approved") { "Central recovery requires approval" }
        val ring = requireNotNull(gradle.startParameter.deliveryKeyring())
        val record = layout.buildDirectory.file("selective/release.record")
        val candidate = gradle.startParameter.projectProperties.getValue("version")
        val snapshot = requireNotNull(destinations).getValue("central")
        tasks.register("resumeSelectiveCentral") { task ->
            task.group = "publishing"
            task.description = "Reconcile a signed Central attempt and recover verified delivery evidence"
            task.doLast { central.resume(candidate, record.get().asFile, repository, snapshot, ring) }
        }
        return
    }
    val release = gradle.startParameter.stageBeforeTag()
    val staging = release || requested.requests(STAGE)
    val restore = requested.requests("restoreSelectiveAttempt")
    val protectedRelease = storage != null && requested.requests("release") && "SNAPSHOT" !in version.toString()
    if (!staging && !requested.requests(PLAN) && !restore && !protectedRelease) return
    require(!(staging && requested.requests(PLAN))) { "Run $PLAN separately before staging or release" }
    val records = layout.buildDirectory.dir("selective").get().asFile
    val receipt = records.resolve("staging.txt")
    val roots = builds.sorted().associateWith { gradle.includedBuild(it).projectDir }
    val attempt = storage?.let {
        require(githubTag != null && destinations != null && destinations.values.all { file -> !file.canonicalFile.startsWith(rootDir.canonicalFile) })
        if (staging || restore || protectedRelease) {
            require(gradle.startParameter.deliveryPolicy() == "approved") { "Selective recovery requires current approval" }
        }
        SelectiveAttempt(
            rootDir,
            layout.buildDirectory.get().asFile,
            it,
            repository,
            requireNotNull(gradle.startParameter.deliveryKeyring()),
            roots.keys,
            githubTag,
            attemptToolchain(
                gradle.gradleVersion,
                providers.gradleProperty("recoveryFingerprintJar").orNull?.let { path ->
                    require(restore || release) { "Only use recoveryFingerprintJar to recover an existing attempt" }
                    file(path)
                },
            ),
        )
    }
    val inputs = StagingInputs(rootDir, roots, previous, repository, uniformVersion, destinations, githubTag, attempt, central, approval != null)
    val strict = gradle.startParameter.strictSelectiveInputs()
    val expected = providers.environmentVariable("VERIFIED_AGGREGATE")
    val requestedVersion = providers.gradleProperty("version").orNull.orEmpty()
    if (restore) {
        require(requested.size == 1 && attempt != null)
        tasks.register("restoreSelectiveAttempt") { task ->
            task.group = "publishing"
            task.description = "Recover a protected signed selective attempt in a fresh checkout"
            task.doLast {
                attempt.verify(requestedVersion, restore = true)
                val saved = receipt.readLines()
                require(saved == inputs.receipt(records, saved[2], requestedVersion, saved.strictSection())) { "Stale selective publication plan" }
            }
        }
        return
    }

    if (staging) {
        require(receipt.isFile && records.resolve("plan.tsv").isFile) { "Missing selective publication plan. Run planSelectivePublication first." }
        val saved = receipt.readLines()
        val comparison = if (release) saved.getOrNull(2).orEmpty() else requestedVersion
        val candidate = if (release) requestedVersion else saved.getOrNull(3).orEmpty()
        val extra = saved.strictSection()
        require(strict == extra.isNotEmpty()) { "Use the same strictSelectiveInputs setting or run planSelectivePublication again." }
        fun verifyPlan() = require(saved == inputs.receipt(records, comparison, candidate, extra)) { "Stale selective publication plan. Run planSelectivePublication again." }
        if (approval != null) {
            stage.configure { task ->
                if (records.resolve("plan.tsv").decisions().values.any { it.action == PublicationAction.ADVANCE }) {
                    require(gradle.startParameter.projectProperties["selectiveKeyring"]?.let { File(it).isFile } == true) {
                        "Provide selectiveKeyring to verify advancing signatures"
                    }
                }
                task.doLast {
                    verifyPlan()
                    approval.stage(candidate)
                }
            }
        }
        if (strict) {
            gradle.taskGraph.whenReady {
                // Diagnose overlapping resources before the broader source and script check.
                verifySelectiveInputs(extra.drop(1), selectiveInputs(builds))
                verifyPlan()
            }
        } else {
            verifyPlan()
        }
        val keyring = gradle.startParameter.deliveryKeyring()
        val delivery = if (release) gradle.startParameter.deliveryPolicy() else null
        if (delivery != null) {
            val targets = requireNotNull(destinations)
            // A skipped release can still trigger finalizers. Revoke old proof before staging or resuming.
            val prepare = tasks.register(PREPARE_DELIVERY) { task ->
                task.group = "publishing"
                task.description = "Invalidate prior delivery proof and verify the planned baseline"
                task.doLast {
                    Files.deleteIfExists(records.resolve("delivery.tsv").toPath())
                    previous.verifyDelivery(previous.readReleaseRecord(), targets, repository, keyring)
                }
            }
            val consumers = if (resumePortal) setOf("deliverSelectiveCentral") else setOf(STAGE, "release", "tag")
            tasks.named { it in consumers }.configureEach { it.requireDeliveryPreparation(prepare) }
            gradle.taskGraph.whenReady { graph ->
                if (consumers.any { graph.hasTask(":$it") }) {
                    check(graph.hasTask(prepare.get())) { "Selective delivery preparation did not complete" }
                }
            }
        } else if (destinations != null) {
            previous.verifyDelivery(previous.readReleaseRecord(), destinations, repository, keyring)
        }
        if (attempt != null) {
            if (release) {
                attempt.verifyForDelivery(candidate, resuming = resumePortal)
                tasks.named { it == "tag" }.configureEach { it.enabled = false }
                tasks.withType(org.gradle.api.tasks.Exec::class.java).named { it.startsWith("githubRelease") }.configureEach { it.enabled = false }
                tasks.named { it == "release" }.configureEach { task ->
                    task.doLast {
                        verifyPlan()
                        attempt.ensurePushed(candidate)
                    }
                }
            } else {
                attempt.verifyAggregate(candidate, expected.orNull)
                require(!attempt.checkTag(candidate)) { "Candidate already tagged" }
                stage.configure { task ->
                    task.doLast {
                        attempt.verifyAggregate(candidate, expected.orNull)
                        verifyPlan()
                        attempt.save(candidate)
                    }
                }
            }
        }
        if (release) {
            delivery?.let { policy ->
                if (central != null) {
                    require(destinations?.keys == if (central.portal == null) setOf("central") else setOf("central", PORTAL))
                    configureCentral(central, records, repository, requireNotNull(destinations), requireNotNull(keyring), policy, ::verifyPlan)
                } else {
                    configureDelivery(records, repository, requireNotNull(destinations), policy, keyring)
                }
            }
            tasks.named { it == "release" || it == "tag" }.configureEach {
                require(version.toString() == candidate) { "Root version $version differs from planned candidate $candidate" }
                it.dependsOn(stage)
            }
        }
    } else {
        // A failed prerequisite must not leave an earlier plan eligible for staging.
        Files.deleteIfExists(receipt.toPath())
        val extra = objects.listProperty(String::class.java)
        if (strict) gradle.taskGraph.whenReady { extra.set(listOf(STRICT_SECTION) + selectiveInputs(builds)) }
        tasks.named(PLAN, PlanSelectivePublication::class.java).configure { task ->
            if (approval != null) task.doFirst { approval.plan(task.candidate.get()) }
            task.doLast {
                attempt?.verifyAggregate(task.candidate.get(), expected.orNull)
                records.resolve("destinations.tsv").writeText(destinations.orEmpty().entries.joinToString("\n") { "${it.key}\t${it.value.absolutePath}" })
                receipt.writeText(inputs.receipt(records, requestedVersion, task.candidate.get(), extra.get()).joinToString("\n"))
            }
        }
    }
}

private fun Task.requireDeliveryPreparation(prepare: Provider<Task>) {
    dependsOn(prepare)
    onlyIf {
        check(prepare.get().completedRelease()) { "Selective delivery preparation did not complete" }
        true
    }
}

fun Project.participateInStaging(exposeSelectiveInputs: (org.gradle.api.invocation.Gradle) -> Unit) {
    val parent = gradle.parent ?: return
    // The root can reach tag through a caller's task. Expose the supplier before the graph is known.
    exposeSelectiveInputs(parent)
    val staging = parent.startParameter.taskNames.requests(STAGE) || parent.startParameter.stageBeforeTag()
    if (!staging) return
    val records = parent.startParameter.currentDir.resolve("build/selective")
    val location = records.resolve("staging.txt")
    val policy = if (parent.startParameter.stageBeforeTag()) parent.startParameter.deliveryPolicy() else null
    val receipt = if (location.isFile) location.readLines() else emptyList()
    if (!records.resolve("plan.tsv").isFile || buildTreePath.removePrefix(":") !in receipt.drop(4).takeWhile { it != STRICT_SECTION }) {
        if (policy != null) blockUnplannedDelivery()
        return
    }
    val repository = File(receipt.first())
    // Included roots can run before the composite script. Apply after their defaults, before children.
    afterEvaluate {
        val deliveryKeyring = parent.startParameter.deliveryKeyring()
        val keyring = deliveryKeyring ?: parent.startParameter.projectProperties["selectiveKeyring"]?.let { File(it) }
        val staging = StagingPlan(records, keyring)
        if (policy != null) {
            val prepare = providers.provider { parent.rootProject.tasks.named(PREPARE_DELIVERY) }.flatMap { it }
            allprojects { producer ->
                producer.tasks.withType(PublishToMavenRepository::class.java).named { it.endsWith("ToSelectiveRepository") }
                    .configureEach { it.requireDeliveryPreparation(prepare) }
            }
        }
        stagePublications(staging, repository)
        if (policy != null) {
            val hosted = parent.startParameter.centralDelivery()
            if (hosted?.portal != null) {
                guardPortal(staging, hosted, policy)
            } else {
                guardDelivery(staging, repository, if (hosted != null) "paused" else policy, deliveryKeyring)
            }
        }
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
    val uniform: String? = null,
    val destinations: Map<String, File>? = null,
    val githubTag: String? = null,
    val attempt: SelectiveAttempt? = null,
    val central: CentralDelivery? = null,
    val coordinated: Boolean,
) {
    val revision = if (coordinated) root.gitRevision() else null

    private fun File.gitRevision(): String {
        val git = ProcessBuilder("git", "rev-parse", "--verify", "HEAD^{commit}").directory(this).start()
        val head = git.inputStream.bufferedReader().use { it.readText().trim() }
        require(git.waitFor() == 0 && head.isNotBlank()) { "Missing Git revision for coordinated publication" }
        return head
    }

    fun receipt(records: File, comparison: String, candidate: String, extra: List<String>): List<String> {
        val digest = MessageDigest.getInstance("SHA-256")
        fun path(file: File) = if (attempt != null && file.startsWith(root)) "./" + file.relativeTo(root).path else file.absolutePath
        val context = listOf(builds.mapValues { path(it.value) }, path(previous), repository, uniform, comparison, candidate, destinations?.toSortedMap(), githubTag)
        extra.forEach { digest.update((it + "\n").toByteArray()) }
        central?.let { digest.update(it.toString().toByteArray()) }
        if (revision != null) {
            digest.update(records.resolve("github-plan").fileDigest().toByteArray())
            require(root.gitRevision() == revision) { "Git revision changed during coordinated publication" }
            digest.update(revision.toByteArray())
        }
        digest.update(context.toString().toByteArray())
        attempt?.let {
            digest.update(it.identity().toString().toByteArray())
            destinations?.toSortedMap()?.values?.forEach { destination -> digest.update(destination.canonicalPath.toByteArray()) }
        }
        val inputs = (builds.values + root).distinct().flatMap { it.productionFiles() }
        val recordFiles = (builds.keys + "plan").flatMap { listOf(records.resolve("$it.tsv"), previous.resolve("$it.tsv")) }
        val proof = if (destinations == null) emptyList() else listOf(previous.resolveSibling("delivery.tsv"))
        (inputs + proof + recordFiles + previous + records.resolve("release.record") + records.resolve("prerequisites.txt") + records.resolve("destinations.tsv")).distinct().sortedBy(::path).forEach { file ->
            digest.update(path(file).toByteArray())
            digest.update(0)
            if (file.isFile) {
                val content = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { it.copyTo(DigestOutputStream(OutputStream.nullOutputStream(), content)) }
                digest.update(content.digest())
            }
        }
        return listOf(repository.absolutePath, digest.digest().toHexString(), comparison, candidate) + builds.keys + extra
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

internal fun attemptToolchain(gradleVersion: String, original: File?): String {
    val runtime = listOf(gradleVersion, System.getProperty("java.runtime.version"), System.getProperty("java.vendor"))
    val plugins = if (original != null) {
        require(original.isFile) { "Supply the original Fingerprint JAR for recovery" }
        listOf(original)
    } else {
        listOf(DeliveryInputs::class.java, DeliveryState::class.java).map { File(it.protectionDomain.codeSource.location.toURI()) }
    }
    return (runtime + plugins.map { it.fileDigest() }).joinToString()
}
