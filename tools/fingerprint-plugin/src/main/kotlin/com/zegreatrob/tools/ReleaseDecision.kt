package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.aggregateHash
import com.zegreatrob.tools.fingerprint.producerNames
import org.gradle.api.Project
import java.io.File

internal const val REPLAY_FILE = "fingerprint-replay.tsv"

internal fun Project.releaseDecisionRequested() = providers.gradleProperty("fingerprintReleaseDecision")
    .map { it.toBooleanStrict() }.getOrElse(false)

// These releases use the same input selection, encoding and publication contribution.
// Invalidate the entire list and change replay-v1 when any of those semantics change.
private val compatibleVersions = listOf("6.0.0", "6.1.0", "6.1.1")

internal class DefaultProducer {
    private var supplied: String? = null

    fun supply(version: String): String = version.also { supplied = it }

    fun compatibleVersions(version: String): List<String> = if (supplied == version) compatibleVersions else emptyList()
}

internal fun exportDecision(decision: String) {
    val output = requireNotNull(System.getenv("GITHUB_OUTPUT")) { "fingerprintReleaseDecision requires GITHUB_OUTPUT" }
    File(output).appendText("decision=$decision\n")
}

private data class Replay(val build: String, val version: String, val hash: String, val aliases: Map<String, String>)

private val hashPattern = Regex("[0-9a-f]{64}")

private fun File.replay(): Replay {
    require(isFile) { "Upgrade all included Fingerprint producers and regenerate $this" }
    val lines = readLines().map { it.split('\t') }
    val header = lines.first()
    require(header.size == 4 && header[0] == "replay-v1" && hashPattern.matches(header[3])) { "Regenerate $this with a compatible Fingerprint" }
    val aliases = lines.drop(1).associate {
        require(it.size == 2 && it.first() in compatibleVersions && hashPattern.matches(it.last()))
        it.first() to it.last()
    }
    return Replay(header[1], header[2], header[3], aliases)
}

internal fun CurrentFiles.matches(previous: CurrentFiles, tag: String): Boolean {
    val before = previous.projects.readLines()
    val after = projects.readLines()
    val producers = replays.map { it.replay() }
    val builds = producers.map { it.build }.toSet()
    require(producers.size == builds.size && before.producerNames() == builds && after.producerNames() == builds) {
        "Restore the original set of Fingerprint producers and retry"
    }
    val header = before.first().split('\t')
    require(before.first() == after.first() && header.size == 3 && header[0] == "fingerprint-v1" && header[1] == tag) {
        "Restore the original project version $tag and targets before retrying"
    }
    val current = producers.map { it.version }.sorted()
    require(log.versions() == current) { "Regenerate all Fingerprint manifests before retrying" }
    val versions = previous.log.versions()
    val contribution = publicationContribution(tag, header[2])
    val previousContribution = previous.publicationContribution(tag, header[2])
    require(aggregateHash(producers.map { it.hash }, contribution) == digest.releaseDigest()) {
        "Restore all current fingerprint inputs and retry"
    }
    val hashes = if (versions == current) {
        producers.map { it.hash }
    } else {
        val old = versions.distinct().singleOrNull()
        require(versions.size == current.size && current.distinct().size == 1 && old != null && producers.all { old in it.aliases }) {
            "Incompatible Fingerprint versions $versions and $current. Retry with the original producer versions."
        }
        producers.map { it.aliases.getValue(old) }
    }
    val saved = requireNotNull(previous.digest.releaseDigest()) { "Restore the original aggregate fingerprint and retry" }
    val equal = aggregateHash(hashes, contribution) == saved
    require(!equal || before == after) { "Project ownership changed despite matching fingerprints. Restore the original producers and retry." }
    val identicalInputs = previousContribution == contribution && previous.log.inputs() == log.inputs()
    require(equal == identicalInputs) { "Inconsistent release evidence. Restore the original fingerprints and retry." }
    return equal
}

private fun File.versions() = readLines().filter { it.startsWith("pluginVersion|") }.map {
    require(it.matches(Regex("pluginVersion\\|[^|]+\\|"))) { "Restore a valid Fingerprint producer manifest" }
    it.split('|')[1]
}.sorted()

private fun File.inputs() = readLines().filterNot { it.startsWith("pluginVersion|") }.sorted()

private fun CurrentFiles.publicationContribution(tag: String, target: String): String = parseManifest(requireNotNull(publications).readLines(), "release").publicationContribution(tag, target)
