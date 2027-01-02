package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.recoverMavenRelease
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File

internal typealias RequiredPublication = com.zegreatrob.tools.archive.RequiredPublication

internal fun requiredPublications(record: PublicationVersions, load: (String) -> File): List<RequiredPublication> = archive.recoverMavenRelease(record.release, record.record(), load)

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
            downloadArchive(origin, temporaryDir)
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
