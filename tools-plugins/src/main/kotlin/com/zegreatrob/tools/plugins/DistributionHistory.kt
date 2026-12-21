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

internal const val DEFERRAL = "Deferred by Tools quota pause"

internal class DeliveryHistory(private val states: Map<String, String>) {
    fun state(channel: Channel, name: String) = states["$channel/$name"] ?: states[channel.name]

    fun channels() = Channel.entries.associateWith { states[it.name] }
}

internal fun distributionStatuses(origin: String) = deliveryHistory(origin).channels()

internal fun deliveryHistory(origin: String): DeliveryHistory {
    require(stable.matches(origin))
    val response = gh("api", "--paginate", "--slurp", "repos/$REPO/commits/$origin/statuses?per_page=100")
    return deliveryHistory(origin, response)
}

internal fun deliveryHistory(origin: String, response: String): DeliveryHistory {
    val pages = JsonSlurper().parseText(response) as List<*>
    require(pages.isNotEmpty()) { "Incomplete GitHub status response for $origin" }
    val statuses = pages.flatMap { it as List<*> }.map { it as Map<*, *> }
    val prefix = "distribution/$origin/"
    val states = statuses.filter { (it["context"] as String).startsWith(prefix) }
        .distinctBy { it["context"] }
        .associate {
            val state = it["state"] as String
            val deferred = state == "pending" && it["description"] == DEFERRAL
            (it["context"] as String).removePrefix(prefix) to if (deferred) "deferred" else state
        }
    return DeliveryHistory(states)
}
