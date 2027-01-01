package com.zegreatrob.tools.archive

import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.archive.internal.PublicationVersions
import com.zegreatrob.tools.archive.internal.readVersions
import java.security.MessageDigest

enum class Channel { Central, Portal }

class ArchiveDelivery(
    internal val origin: String,
    internal val channel: Channel,
    internal val name: String,
    internal val state: DeliveryState?,
)

enum class MissingArchive { UNPUBLISHED, MISSING_MANIFEST, MISSING_VERSIONS }

/** A snapshot from the caller's trusted release store. Read again at each approval gate. */
class ArchiveEvidence private constructor(
    internal val version: String,
    internal val absence: String?,
    internal val manifest: String?,
    internal val versions: PublicationVersions?,
    private val history: List<ArchiveDelivery>,
    identities: List<String> = emptyList(),
) {
    internal val deliveries = history.groupBy { Triple(it.origin, it.channel, it.name) }

    internal val identity = MessageDigest.getInstance("SHA-256").run {
        fun include(value: String) {
            val bytes = value.toByteArray()
            update("${bytes.size}:".toByteArray())
            update(bytes)
        }
        include(version)
        include(absence.orEmpty())
        include(manifest.orEmpty())
        include(versions?.record().orEmpty())
        history.sortedWith(compareBy(ArchiveDelivery::origin, ArchiveDelivery::channel, ArchiveDelivery::name)).forEach {
            include(it.origin)
            include(it.channel.name)
            include(it.name)
            include(it.state.toString())
        }
        identities.forEach(::include)
        digest().toHexString()
    }

    internal fun boundTo(repository: String, releases: List<String>) = ArchiveEvidence(version, absence, manifest, versions, history, listOf(repository) + releases)

    companion object {
        fun firstRelease() = ArchiveEvidence("0.0.0", "first-release", null, null, emptyList())

        fun missing(version: String, reason: MissingArchive) = ArchiveEvidence(version, reason.name.lowercase().replace('_', '-'), null, null, emptyList())

        fun published(version: String, fingerprints: String, versions: String, history: List<ArchiveDelivery>) = ArchiveEvidence(
            version,
            null,
            fingerprints,
            requireNotNull(readVersions(version, versions)) { "Contradictory publication versions for $version" },
            history,
        )
    }
}
