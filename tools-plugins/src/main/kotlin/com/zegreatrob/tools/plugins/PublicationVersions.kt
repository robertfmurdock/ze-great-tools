package com.zegreatrob.tools.plugins

internal typealias Channel = com.zegreatrob.tools.archive.Channel
internal typealias Publication = com.zegreatrob.tools.archive.internal.Publication
internal typealias Version = com.zegreatrob.tools.archive.internal.Version
internal typealias PublicationVersions = com.zegreatrob.tools.archive.internal.PublicationVersions
internal typealias PublicationAssignment = com.zegreatrob.tools.archive.PublicationAssignment
internal typealias PublicationFile = com.zegreatrob.tools.archive.internal.PublicationFile

internal fun readVersions(expected: String, text: String) = com.zegreatrob.tools.archive.internal.readVersions(expected, text)
internal fun PublicationVersions.summary() = buildString {
    append("Publication choices for $release. Registry availability is unverified.\n")
    append("\nMaven Central — dependencies block\n")
    val bom = Publication(Channel.Central, "com.zegreatrob.tools:tools-bom")
    val version = entries[bom]
    append(if (version == null) "Tools BOM version unknown\n" else "implementation(platform(\"${bom.name}:${version.number}\"))\n")
    append("\nGradle Plugin Portal — plugins block\n")
    entries.forEach { (publication, selected) ->
        if (publication.channel == Channel.Portal) {
            append(if (selected == null) "${publication.name} version unknown\n" else "${publication.request(selected.number)}\n")
        }
    }
}

internal fun Publication.request(number: String) = "id(\"$name\") version \"$number\""

internal fun PublicationVersions.dashboardVersion(): String {
    val version = requireNotNull(entries[dashboard]) { "Missing Dashboard version at $release" }
    require(stable.matches(version.number) && version.number == version.origin && !newer(version.number, release)) {
        "Invalid Dashboard origin at $release"
    }
    return version.number
}
