package com.zegreatrob.tools.archive.internal

import com.zegreatrob.tools.archive.Channel

data class Publication(val channel: Channel, val name: String)

data class Version(val number: String, val origin: String)

data class PublicationVersions(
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
}

fun readVersions(expected: String, text: String): PublicationVersions? {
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
