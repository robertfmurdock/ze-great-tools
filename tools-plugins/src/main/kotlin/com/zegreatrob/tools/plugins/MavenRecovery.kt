package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.CentralAvailability
import com.zegreatrob.tools.PublishedDelivery
import com.zegreatrob.tools.archive.readMavenArchive
import java.io.File

private const val BOM = "com.zegreatrob.tools:tools-bom"

internal typealias MavenArchive = com.zegreatrob.tools.archive.MavenArchive

internal fun readArchive(version: String, asset: File) = archive.readMavenArchive(version, asset)

internal typealias Availability = CentralAvailability

internal class MavenRecovery(val states: Map<String, Availability>, private val missing: Map<String, ByteArray>, val problems: Map<String, String>) {
    fun retryFiles(): Map<String, ByteArray> {
        require(states.entries.single { it.key.startsWith("$BOM:") }.value == Availability.PRESENT) { "Confirm the published BOM before repair" }
        require(states.values.all { it == Availability.PRESENT || it == Availability.MISSING }) {
            "Check conflicting files, partial publication and pending staging operations before retry"
        }
        return missing
    }
}

internal fun recovery(version: String, asset: (String) -> File, remote: (String) -> String?): MavenRecovery {
    require(stable.matches(version)) { "Expected the published BOM version in X.Y.Z form" }
    val archives = mutableMapOf<String, MavenArchive>()
    fun archive(origin: String) = archives.getOrPut(origin) { readArchive(origin, asset(origin)) }
    val release = try {
        archive(version)
    } catch (failure: Exception) {
        throw IllegalStateException("Cannot verify $BOM:$version. Check central.zip at $version, access and digest.", failure)
    }
    require(release.versions[BOM] == version) { "BOM omitted for $version. Select the actual published BOM version." }
    val problems = mutableMapOf<String, String>()
    val states = linkedMapOf<String, Availability>()
    val missing = mutableMapOf<String, ByteArray>()
    fun visit(name: String) {
        val origin = release.versions.getValue(name)
        val gav = "$name:$origin"
        if (gav in states) return
        val source = try {
            archive(origin)
        } catch (failure: Exception) {
            states[gav] = Availability.UNCERTAIN
            problems[gav] = "Check central.zip at $origin, access and digest. ${failure.message}"
            return
        }
        val files = source.publication(name)
        val state = PublishedDelivery.availability(files, remote)
        states[gav] = state
        if (state == Availability.MISSING) missing.putAll(files.mapValues { it.value.bytes })
        source.references(name).forEach {
            require(source.versions[it] == release.versions[it]) { "Version conflict for $it in $gav" }
            visit(it)
        }
    }
    visit(BOM)
    return MavenRecovery(states, missing, problems)
}
