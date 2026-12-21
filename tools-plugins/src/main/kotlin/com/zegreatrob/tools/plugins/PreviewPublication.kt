package com.zegreatrob.tools.plugins

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.security.MessageDigest

@DisableCachingByDefault(because = "Always checks staged evidence and prints the preview")
abstract class PreviewPublication : DefaultTask() {
    @get:Input
    abstract val comparisonVersion: Property<String>

    @get:Input
    @get:Option(option = "candidate", description = "Fresh stable release version")
    abstract val candidate: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val comparison: RegularFileProperty

    @get:Internal
    abstract val toolsDirectory: DirectoryProperty

    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val assets: DirectoryProperty

    @get:Optional
    @get:Input
    @get:Option(option = "absence", description = "Confirmed first-release, unpublished, missing-manifest or missing-versions")
    abstract val absence: Property<String>

    @get:Input
    @get:Option(option = "require-listing", description = "Require a successfully retrieved GitHub release listing")
    val requireListing: Property<Boolean> = project.objects.property(Boolean::class.java).convention(false)

    @get:Input
    @get:Option(option = "prepare", description = "Bind this preview to the saved stable candidate and staged release evidence")
    val prepare: Property<Boolean> = project.objects.property(Boolean::class.java).convention(false)

    @get:OutputFile
    abstract val plan: RegularFileProperty

    fun configurePreparation(sources: FileCollection, previousVersion: Provider<String>, expectedAbsence: Provider<String>) {
        val root = project.rootDir
        val build = root.resolve("build")
        val inventory = build.resolve("planned/publication-fingerprints.tsv")
        val cliInputs = root.resolve("command-line-tools/build/cli-inputs.tsv")
        val cliRecord = build.resolve("planned/$CLI_RECORD")
        val downloads = build.resolve("planned/cli-downloads.md")
        val receipt = build.resolve("planned/preview.sha256")
        val files = project.files(sources, build.resolve("candidate"), build.resolve("candidate.sha256"), build.resolve(DASHBOARD_RECORD), cliInputs)
        inputs.files(prepare.map { if (it) files else emptyList<File>() }).withPathSensitivity(PathSensitivity.RELATIVE)
        outputs.files(prepare.map { if (it) listOf(inventory, receipt, cliRecord, downloads) else emptyList() })
        doLast {
            if (prepare.get()) {
                require(requireListing.get() && absence.orNull == expectedAbsence.orNull) { "Preview must use the staged release evidence" }
                manifest.get().asFile.copyTo(inventory, overwrite = true)
                val cli = prepareCliPlan(candidate.get(), comparisonVersion.get(), cliInputs, assets.orNull?.asFile, temporaryDir)
                cliRecord.writeText(cli.record())
                downloads.writeText(cli.downloads())
                logger.quiet(cli.downloads())
                val hash = publicationReceipt(root, assets.orNull?.asFile, previousVersion.getOrElse("0.0.0"), expectedAbsence.orNull, sources.files)
                receipt.writeText(hash)
            }
        }
    }

    @TaskAction
    fun preview() {
        val output = plan.get().asFile
        java.nio.file.Files.deleteIfExists(output.toPath())
        val version = comparisonVersion.get()
        val next = candidate.get()
        require(stable.matches(next) && stable.matches(version) && newer(next, version)) { "Expected a fresh stable candidate after $version" }
        val current = manifest.get().asFile
        val graph = inventory(current, toolsDirectory.get().asFile, version)
        val report = comparison.get().asFile
        val directory = assets.orNull?.asFile
        val release = releaseEvidence(version, directory, absence.orNull, requireListing.get())
        val baseline = if (release.absence != null) {
            Baseline(release.identity, "full: ${release.absence}")
        } else {
            baseline(version, requireNotNull(directory), report, release.identity, graph.keys)
        }
        val result = publicationPlan(next, version, current.digest(), graph, baseline)
        if (result.mode == "selective" && requireListing.get()) {
            val history = requireNotNull(directory).resolve(HISTORY)
            require(history.isFile) { "Uncertain distribution history. Run stageDistributionHistory before planning." }
            val reusable = history.readLines().map { it.split('\t') }.filter { it[2] in setOf("success", "deferred") }
                .map { Triple(it[0], it[1], it[3]) }.toSet()
            val blocked = result.decisions.filter { it.action == "retain" && Triple(it.version, it.channel.name, it.name) !in reusable }
            require(blocked.isEmpty()) {
                blocked.joinToString("\n") { "Unconfirmed ${it.channel} delivery of ${it.name}:${it.version}. Check distribution before retaining." }
            }
        }
        val plan = if (prepare.get()) {
            val previous = if (release.absence == null) {
                requireNotNull(readVersions(version, requireNotNull(directory).resolve("publication-versions.tsv").readText()))
            } else {
                null
            }
            val chosen = prepareDashboard(next, previous, output.parentFile.resolve(DASHBOARD_RECORD), temporaryDir)
            val decision = if (chosen == next) {
                Decision(dashboard.name, next, "advance", "new or changed Dashboard publication", Channel.Portal)
            } else {
                Decision(dashboard.name, chosen, "retain", "verified archive and Portal publication", Channel.Portal)
            }
            result.copy(decisions = result.decisions + decision)
        } else {
            result.copy(decisions = result.decisions + Decision(dashboard.name, next, "advance", "unverified preview", Channel.Portal))
        }
        output.writeText(plan.record())
        logger.quiet(plan.preview())
    }
}

private data class PublicationPlan(
    val candidate: String,
    val comparisonVersion: String,
    val inventoryDigest: String,
    val evidence: String,
    val mode: String,
    val selected: Long,
    val full: Long,
    val decisions: List<Decision>,
) {
    fun record() = buildString {
        appendLine("publication-plan-v1\t$candidate\t$comparisonVersion\t$inventoryDigest\t$evidence\t$mode\t$selected\t$full")
        decisions.forEach { appendLine("${it.channel}\t${it.name}\t${it.version}\t${it.action}\t${it.reason}") }
    }

    fun preview() = buildString {
        appendLine("Tools $candidate: $mode. Estimated Central bytes $selected of $full, saving ${full - selected} at $comparisonVersion")
        decisions.forEach { appendLine("${it.channel} ${it.action} ${it.name}:${it.version} — ${it.reason}") }
    }
}

private fun publicationPlan(
    next: String,
    version: String,
    digest: String,
    graph: Map<String, PublicationPayload>,
    baseline: Baseline,
): PublicationPlan {
    val central = select(graph, next, baseline)
    val decisions = central + central.mapNotNull { it.portal() }
    val full = graph.values.sumOf { it.bytes }
    val selected = central.filter { it.action == "advance" }.sumOf { graph.getValue(it.name).bytes }
    return PublicationPlan(next, version, digest, baseline.evidence, baseline.reason, selected, full, decisions)
}

internal fun File.digest() = MessageDigest.getInstance("SHA-256").digest(readBytes()).toHexString()

internal val stable = Regex("""(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)""")

internal fun newer(a: String, b: String) = a.split('.').zip(b.split('.'))
    .firstOrNull { it.first != it.second }?.let { it.first.toBigInteger() > it.second.toBigInteger() } == true

private data class Baseline(
    val evidence: String,
    val reason: String,
    val versions: Map<String, String> = emptyMap(),
    val changes: Map<String, String> = emptyMap(),
)

private fun baseline(version: String, directory: File, report: File, identity: String, current: Set<String>): Baseline {
    val manifest = directory.resolve("publication-fingerprints.tsv")
    val record = directory.resolve("publication-versions.tsv")
    require(manifest.isFile && record.isFile) { "Uncertain previous release assets" }
    val evidence = "$identity:${manifest.digest()}:${record.digest()}:${report.digest()}"
    val entries = requireNotNull(readVersions(version, record.readText())) { "Contradictory publication versions for $version" }.entries
    val versions = entries.filterKeys { it.channel == Channel.Central }.mapKeys { it.key.name }
    val plugins = entries.filterKeys { it.channel == Channel.Portal && it != dashboard }.mapKeys { it.key.name }
    val markers = versions.keys.mapNotNull { name -> markerId(name)?.let { it to versions[name] } }.toMap()
    require(versions.isNotEmpty() && plugins == markers) { "Contradictory publication versions for $version" }
    val comparison = report.readLines()
    require(comparison.first() == "publication-comparison-v1\tcomplete") { comparison.first() }
    val rows = comparison.drop(1).map { it.split('\t') }.groupBy { "${it[0]}:${it[1]}" }
    require(rows.filterValues { it.first()[3] != "removed" }.keys == current) { "Comparison does not cover current publications" }
    val previous = rows.filterValues { it.first()[3] != "added" }.keys
    require(versions.keys == previous) { "Contradictory publication versions for $version" }
    if (versions.values.all { it == null }) return Baseline(evidence, "full: unknown Tools versions")
    require(versions.values.all { it != null && stable.matches(it.number) && !newer(it.number, version) && it.number == it.origin }) {
        "Contradictory publication versions for $version"
    }
    val changes = rows.filterValues { it.first()[3] != "unchanged" }.mapValues { (_, files) ->
        val prefix = if (files.first()[3] == "added") "new publication: " else ""
        prefix + files.joinToString(", ") { "${it[6]} ${it[4]}" + if (it[5].isEmpty()) "" else ":${it[5]}" }
    }
    return Baseline(evidence, "selective", versions.mapValues { requireNotNull(it.value).number }, changes)
}

internal fun markerId(name: String) = name.substringBefore(':').takeIf { name == "$it:$it.gradle.plugin" }

private data class Decision(
    val name: String,
    val version: String,
    val action: String,
    val reason: String,
    val channel: Channel = Channel.Central,
) {
    fun portal() = markerId(name)?.let { Decision(it, version, action, name, Channel.Portal) }
}

private fun select(graph: Map<String, PublicationPayload>, next: String, baseline: Baseline): List<Decision> {
    val reasons = baseline.changes.toMutableMap()
    if (baseline.versions.isEmpty()) graph.keys.forEach { reasons[it] = baseline.reason }
    do {
        val before = reasons.size
        graph.forEach { (name, payload) ->
            val dependency = payload.references.firstOrNull { it in reasons }
            if (dependency != null) reasons.putIfAbsent(name, "$dependency -> ${reasons[dependency]}")
        }
    } while (before != reasons.size)
    return (graph.keys + baseline.versions.keys).sorted().map { name ->
        when {
            name !in graph -> Decision(name, baseline.versions.getValue(name), "remove", "removed from inventory")
            name in reasons -> Decision(name, next, "advance", reasons.getValue(name))
            else -> Decision(name, baseline.versions.getValue(name), "retain", "unchanged")
        }
    }
}
