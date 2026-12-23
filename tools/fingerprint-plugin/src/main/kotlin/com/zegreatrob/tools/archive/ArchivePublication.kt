package com.zegreatrob.tools.archive

import com.zegreatrob.tools.advancementReasons
import com.zegreatrob.tools.compareManifests
import com.zegreatrob.tools.parseManifest
import java.io.File
import java.security.MessageDigest

class ArchivePublication(
    val build: String,
    val group: String,
    val independentPlugin: String? = null,
    val allowDeferred: Boolean = false,
) {
    fun plan(next: String, version: String, current: File, producer: File, directory: File?, absence: String?, requireListing: Boolean = true, independentVersion: String? = null): PublicationPlan {
        require(stable.matches(next) && stable.matches(version) && newer(next, version)) { "Expected a fresh stable candidate after $version" }

        val graph = inventory(current, producer, if (absence == "first-release" && version == "0.0.0") next else version)

        val release = releaseEvidence(version, directory, absence, requireListing)
        val baseline = if (release.absence != null) {
            Baseline(release.identity, "full: ${release.absence}")
        } else {
            baseline(version, requireNotNull(directory), current, release.identity)
        }
        val result = publicationPlan(next, version, current.digest(), graph, baseline)
        if (result.mode == "selective" && requireListing) {
            val history = requireNotNull(directory).resolve("distribution.tsv")
            require(history.isFile) { "Uncertain distribution history. Run stageDistributionHistory before planning." }
            val states = history.readLines().map { it.split('\t') }.onEach {
                require(it.size == 4) { "Malformed delivery history" }
            }.groupBy { Triple(it[0], it[1], it[3]) }
            val blocked = result.decisions.filter { decision ->
                if (decision.action != "retain") return@filter false
                val rows = states[Triple(decision.version, decision.channel.name, decision.name)].orEmpty()
                require(rows.size <= 1) { "Conflicting delivery history for ${decision.name}:${decision.version}" }
                val state = rows.singleOrNull()?.get(2)
                state != "success" && !(allowDeferred && state == "deferred")
            }
            require(blocked.isEmpty()) {
                blocked.joinToString("\n") { "Unconfirmed ${it.channel} delivery of ${it.name}:${it.version}. Check distribution before retaining." }
            }
        }
        val plugin = independentPlugin ?: return result
        val chosen = requireNotNull(independentVersion)
        val decision = if (chosen == next) {
            Decision(plugin, next, "advance", "independent selection", Channel.Portal)
        } else {
            Decision(plugin, chosen, "retain", "verified origin", Channel.Portal)
        }
        return result.withPlugin(decision)
    }
}

class PublicationPlan internal constructor(
    val candidate: String,
    val comparisonVersion: String,
    val inventoryDigest: String,
    val evidence: String,
    val mode: String,
    val selected: Long,
    val full: Long,
    internal val decisions: List<Decision>,
) {
    internal fun withPlugin(decision: Decision) = PublicationPlan(candidate, comparisonVersion, inventoryDigest, evidence, mode, selected, full, decisions + decision)

    fun record() = buildString {
        appendLine("publication-plan-v1\t$candidate\t$comparisonVersion\t$inventoryDigest\t$evidence\t$mode\t$selected\t$full")
        decisions.forEach { appendLine("${it.channel}\t${it.name}\t${it.version}\t${it.action}\t${it.reason}") }
    }

    fun preview() = buildString {
        appendLine("Release $candidate: $mode. Estimated Central bytes $selected of $full, saving ${full - selected} at $comparisonVersion")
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

private fun ArchivePublication.baseline(version: String, directory: File, current: File, identity: String): Baseline {
    val manifest = directory.resolve("publication-fingerprints.tsv")
    val record = directory.resolve("publication-versions.tsv")
    require(manifest.isFile && record.isFile) { "Uncertain previous release assets" }
    val entries = requireNotNull(readVersions(version, record.readText())) { "Contradictory publication versions for $version" }.entries
    val versions = entries.filterKeys { it.channel == Channel.Central }.mapKeys { it.key.name }
    val plugins = entries.filterKeys { it.channel == Channel.Portal && it.name != independentPlugin }.mapKeys { it.key.name }
    val markers = versions.keys.mapNotNull { name -> markerId(name)?.let { it to versions[name] } }.toMap()
    require(versions.isNotEmpty() && plugins == markers) { "Contradictory publication versions for $version" }
    val before = parseManifest(manifest.readLines(), "baseline")
    val after = parseManifest(current.readLines(), "candidate")
    val findings = compareManifests(before, after)
    val previous = before.publications.keys.map { it.toString() }.toSet()
    require(versions.keys == previous) { "Contradictory publication versions for $version" }
    if (versions.values.all { it == null }) return Baseline(identity, "full: unknown versions")
    require(versions.values.all { it != null && stable.matches(it.number) && !newer(it.number, version) && it.number == it.origin }) {
        "Contradictory publication versions for $version"
    }
    val changes = findings.filter { it.status != "unchanged" }.associate { finding ->
        val prefix = if (finding.status == "added") "new publication: " else ""
        finding.key.toString() to (prefix + finding.differences.entries.joinToString(", ") { (role, change) -> "$change $role" })
    }
    return Baseline(identity, "selective", versions.mapValues { requireNotNull(it.value).number }, changes)
}

fun markerId(name: String) = name.substringBefore(':').takeIf { name == "$it:$it.gradle.plugin" }

internal data class Decision(
    val name: String,
    val version: String,
    val action: String,
    val reason: String,
    val channel: Channel = Channel.Central,
) {
    fun portal() = markerId(name)?.let { Decision(it, version, action, name, Channel.Portal) }
}

private fun select(graph: Map<String, PublicationPayload>, next: String, baseline: Baseline): List<Decision> {
    val changes = if (baseline.versions.isEmpty()) graph.mapValues { baseline.reason } else baseline.changes
    val reasons = advancementReasons(graph.mapValues { it.value.references }, changes) { dependency, reason ->
        "$dependency -> $reason"
    }
    return (graph.keys + baseline.versions.keys).sorted().map { name ->
        when {
            name !in graph -> Decision(name, baseline.versions.getValue(name), "remove", "removed from inventory")
            name in reasons -> Decision(name, next, "advance", reasons.getValue(name))
            else -> Decision(name, baseline.versions.getValue(name), "retain", "unchanged")
        }
    }
}
