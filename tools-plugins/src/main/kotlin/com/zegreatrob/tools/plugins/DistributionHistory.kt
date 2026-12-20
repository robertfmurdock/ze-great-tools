package com.zegreatrob.tools.plugins

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

internal const val HISTORY = "distribution.tsv"

@DisableCachingByDefault(because = "Reads current GitHub statuses for release origins")
abstract class StageDistributionHistory : DefaultTask() {
    @get:Input abstract val previous: Property<String>

    @get:Internal abstract val assets: DirectoryProperty

    @TaskAction
    fun stage() {
        val directory = assets.get().asFile
        val target = directory.resolve(HISTORY)
        java.nio.file.Files.deleteIfExists(target.toPath())
        val record = directory.resolve("publication-versions.tsv")
        if (!record.isFile) return
        val versions = readVersions(previous.get(), record.readText()) ?: return
        val origins = versions.entries.values.filterNotNull().map { it.origin }.distinct()
        val history = origins.flatMap { origin ->
            val statuses = distributionStatuses(origin)
            Channel.entries.map { channel ->
                "$origin\t$channel\t${statuses[channel] ?: "unknown"}"
            }
        }
        target.writeText(history.joinToString("\n"))
    }
}

internal fun distributionStatuses(origin: String): Map<Channel, String?> {
    require(stable.matches(origin))
    val response = gh("api", "--paginate", "--slurp", "repos/$REPO/commits/$origin/statuses?per_page=100")
    val pages = JsonSlurper().parseText(response) as List<*>
    require(pages.isNotEmpty()) { "Incomplete GitHub status response for $origin" }
    val statuses = pages.flatMap { it as List<*> }.map { it as Map<*, *> }
    return Channel.entries.associateWith { channel ->
        statuses.firstOrNull { it["context"] == "distribution/$origin/$channel" }?.let { it["state"] as String }
    }
}
