package com.zegreatrob.tools.plugins

internal enum class Channel { Central, Portal }

internal data class Publication(val channel: Channel, val name: String)

internal data class Version(val number: String, val origin: String)

internal data class PublicationVersions(
    val release: String,
    val entries: Map<Publication, Version?>,
) {
    fun record() = buildString {
        append("publication-versions-v1\t$release\n")
        entries.forEach { (publication, version) ->
            val status = when (version?.origin) {
                null -> "unknown"
                release -> "selected"
                else -> "retained"
            }
            append("${publication.channel}\t${publication.name}\t$status\t${version?.number.orEmpty()}\t${version?.origin.orEmpty()}\n")
        }
    }

    fun summary() = buildString {
        append("Publication choices for $release. Registry availability is unverified.\n")
        append("\nMaven Central — dependencies block\n")
        val bom = Publication(Channel.Central, "com.zegreatrob.tools:tools-bom")
        val version = entries[bom]
        append(if (version == null) "Tools BOM version unknown\n" else "implementation(platform(\"${bom.name}:${version.number}\"))\n")
        append("\nGradle Plugin Portal — plugins block\n")
        entries.forEach { (publication, selected) ->
            if (publication.channel == Channel.Portal) {
                append(if (selected == null) "${publication.name} version unknown\n" else "id(\"${publication.name}\") version \"${selected.number}\"\n")
            }
        }
    }
}

internal fun publicationVersions(
    release: String,
    publications: Set<Publication>,
    previous: PublicationVersions?,
    selected: (Publication) -> Boolean,
) = PublicationVersions(
    release,
    publications.sortedWith(compareBy(Publication::channel, Publication::name)).associateWith {
        if (selected(it)) Version(release, release) else previous?.entries?.get(it)
    },
)

internal fun readVersions(expected: String, text: String): PublicationVersions? {
    val rows = text.removeSuffix("\n").lines()
    if (rows.first() != "publication-versions-v1\t$expected") return null
    val entries = rows.drop(1).associate { line ->
        val fields = line.split('\t')
        if (fields.size != 5) return null
        val (destination, name, status, number, origin) = fields
        val channel = Channel.entries.find { it.name == destination } ?: return null
        val version = when {
            status == "unknown" -> null
            !versionPattern.matches(number) || !versionPattern.matches(origin) -> return null
            status == "selected" && number != expected -> return null
            else -> Version(number, origin)
        }
        Publication(channel, name) to version
    }
    return PublicationVersions(expected, entries).takeIf { it.record() == text }
}

private val versionPattern = Regex("""[0-9]+\.[0-9]+\.[0-9]+""")
