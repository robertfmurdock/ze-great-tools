package com.zegreatrob.tools.archive

import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.advancementReasons
import com.zegreatrob.tools.archive.internal.Publication
import com.zegreatrob.tools.archive.internal.PublicationPayload
import com.zegreatrob.tools.archive.internal.inventory
import com.zegreatrob.tools.archive.internal.markerId
import com.zegreatrob.tools.compareManifests
import com.zegreatrob.tools.parseManifest
import java.io.File
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest

class ArchivePublication(
    internal val build: String,
    internal val group: String,
    internal val independentPlugin: String? = null,
    internal val allowDeferred: Boolean = false,
) {
    internal fun plan(next: String, current: File, producer: File, release: ArchiveEvidence, independentVersion: String? = null): PublicationPlan {
        val result = compare(next, current, producer, release, independentVersion)
        val blocked = result.decisions.filter { decision ->
            if (decision.action != "retain" || (decision.channel == Channel.Portal && decision.name == independentPlugin)) return@filter false
            val rows = release.deliveries[Triple(decision.version, decision.channel, decision.name)].orEmpty()
            require(rows.size <= 1) { "Conflicting delivery history for ${decision.name}:${decision.version}" }
            val state = rows.singleOrNull()?.state
            state != DeliveryState.SUCCESS && !(allowDeferred && state == DeliveryState.DEFERRED)
        }
        require(blocked.isEmpty()) {
            blocked.joinToString("\n") { "Unconfirmed ${it.channel} delivery of ${it.name}:${it.version}. Check distribution before retaining." }
        }
        return result
    }

    internal fun compare(next: String, current: File, producer: File, release: ArchiveEvidence, independentVersion: String?): PublicationPlan {
        val version = release.version
        require(stable.matches(next) && stable.matches(version) && newer(next, version)) { "Expected a fresh stable candidate after $version" }

        val graph = inventory(current, producer, if (release.absence == "first-release" && version == "0.0.0") next else version)

        val baseline = if (release.absence != null) {
            Baseline(release.identity, "full: ${release.absence}")
        } else {
            baseline(release, current)
        }
        val result = publicationPlan(next, version, current.digest(), graph, baseline)
        val plugin = independentPlugin ?: return result
        val chosen = requireNotNull(independentVersion)
        require(chosen == next || chosen == release.pluginOrigin(plugin)) { "Unexpected independent plugin origin" }
        val decision = if (chosen == next) {
            Decision(plugin, next, "advance", "independent selection", Channel.Portal)
        } else {
            Decision(plugin, chosen, "retain", "verified origin", Channel.Portal)
        }
        return result.withPlugin(decision)
    }
}

internal class PublicationPlan(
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

internal fun File.digest(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    DigestInputStream(inputStream(), digest).use { it.transferTo(OutputStream.nullOutputStream()) }
    return digest.digest().toHexString()
}

internal val stable = Regex("""(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)""")

internal fun newer(a: String, b: String) = a.split('.').zip(b.split('.'))
    .firstOrNull { it.first != it.second }?.let { it.first.toBigInteger() > it.second.toBigInteger() } == true

private data class Baseline(
    val evidence: String,
    val reason: String,
    val versions: Map<String, String> = emptyMap(),
    val changes: Map<String, String> = emptyMap(),
)

private fun ArchivePublication.baseline(release: ArchiveEvidence, current: File): Baseline {
    val version = release.version
    val identity = release.identity
    val entries = requireNotNull(release.versions).entries
    val versions = entries.filterKeys { it.channel == Channel.Central }.mapKeys { it.key.name }
    val plugins = entries.filterKeys { it.channel == Channel.Portal && it.name != independentPlugin }.mapKeys { it.key.name }
    val markers = versions.keys.mapNotNull { name -> markerId(name)?.let { it to versions[name] } }.toMap()
    require(versions.isNotEmpty() && plugins == markers) { "Contradictory publication versions for $version" }
    val before = parseManifest(requireNotNull(release.manifest).reader().readLines(), "baseline")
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

internal fun ArchiveEvidence.pluginOrigin(plugin: String): String? {
    val previous = versions ?: return null
    val origin = requireNotNull(previous.entries[Publication(Channel.Portal, plugin)]) { "Missing $plugin origin" }
    require(stable.matches(origin.number) && origin.number == origin.origin && !newer(origin.number, version))
    return origin.number
}
