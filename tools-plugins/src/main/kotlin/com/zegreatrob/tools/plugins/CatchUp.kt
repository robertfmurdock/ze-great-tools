package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.PublishedModule
import com.zegreatrob.tools.archive.internal.markerId
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

internal class RequiredPublication(override val name: String, override val archive: MavenArchive) : PublishedModule<MavenArchive> {
    override val files = archive.publication(name)
    val plugin = markerId(name)
}

internal fun requiredPublications(record: PublicationVersions, load: (String) -> MavenArchive): List<RequiredPublication> {
    val central = record.entries.filterKeys { it.channel == Channel.Central }.mapKeys { it.key.name }
    val plugins = record.entries.filterKeys { it.channel == Channel.Portal && it != dashboard }.mapKeys { it.key.name }
    require(central.isNotEmpty() && plugins.keys == central.keys.mapNotNull(::markerId).toSet())
    val archives = mutableMapOf<String, MavenArchive>()
    val visited = mutableSetOf<String>()
    val result = mutableListOf<RequiredPublication>()
    fun visit(name: String) {
        // Multiplatform variants can refer back to their root in the same deployment.
        if (!visited.add(name)) return
        val version = requireNotNull(central[name]) { "Unknown origin for $name" }
        require(version.origin == version.number && !newer(version.number, record.release))
        val archive = archives.getOrPut(version.origin) { load(version.origin) }
        require(archive.version == version.number)
        val publication = RequiredPublication(name, archive)
        publication.plugin?.let { require(plugins[it] == version) { "Portal version differs for $it" } }
        archive.references(name).forEach {
            require(archive.versions[it] == central[it]?.number) { "Version conflict for $it in $name" }
            visit(it)
        }
        result.add(publication)
    }
    central.keys.forEach(::visit)
    return result
}

@DisableCachingByDefault(because = "Reads live GitHub delivery history")
abstract class PreviewCatchUp : DefaultTask() {
    @get:Input
    @get:Option(option = "release", description = "Published GitHub release version")
    abstract val release: Property<String>

    @TaskAction
    fun preview() {
        val version = release.get()
        val record = PublishedRelease(version).download("publication-versions.tsv", temporaryDir.resolve("record.tsv"))
        val versions = requireNotNull(readVersions(version, record.readText()))
        val required = requiredPublications(versions) { origin ->
            readArchive(origin, downloadArchive(origin, temporaryDir), temporaryDir.resolve(origin))
        }
        val history = required.map { it.origin }.distinct().associateWith(::deliveryHistory)
        required.forEach { item ->
            fun report(channel: Channel, name: String) {
                val state = history.getValue(item.origin).state(channel, name)
                val action = when (state) {
                    "success" -> "skip"
                    "cleared" -> "retry authorized"
                    "deferred" -> "due on the next eligible stable release if still selected"
                    else -> "inspect before retry"
                }
                logger.quiet("$channel $name ${item.origin} ${state ?: "unknown"} — $action")
            }
            report(Channel.Central, item.name)
            item.plugin?.let { report(Channel.Portal, it) }
        }
    }
}
