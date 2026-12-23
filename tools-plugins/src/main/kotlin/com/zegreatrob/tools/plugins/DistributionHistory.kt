package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.DeliveryEvidence
import com.zegreatrob.tools.DeliveryState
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
        val tools = versions.entries.filterKeys { it != dashboard }
        if (tools.values.all { it == null }) return
        val required = requiredPublications(versions) { origin ->
            readArchive(origin, downloadArchive(origin, temporaryDir), temporaryDir.resolve(origin))
        }
        val statuses = required.map { it.origin }.distinct().associateWith(::deliveryHistory)
        val history = tools.map { (publication, version) ->
            val origin = requireNotNull(version).origin
            val state = statuses.getValue(origin).state(publication.channel, publication.name)
            "$origin\t${publication.channel}\t${state ?: "unknown"}\t${publication.name}"
        }
        target.writeText(history.joinToString("\n"))
    }
}

internal const val DEFERRAL = "Deferred by Tools quota pause"

internal class DeliveryHistory(private val states: Map<String, DeliveryState>) {
    val dashboardDelivered get() = states["Dashboard"] == DeliveryState.SUCCESS
    val central = evidence(Channel.Central)
    val portal = evidence(Channel.Portal)

    private fun evidence(channel: Channel) = DeliveryEvidence(
        states[channel.name],
        states.filterKeys { it.startsWith("$channel/") }.mapKeys { it.key.substringAfter('/') },
    )

    fun state(channel: Channel, name: String) = when (channel) {
        Channel.Central -> central
        Channel.Portal -> portal
    }[name]?.name?.lowercase()
}

internal fun writeStatus(archive: MavenArchive, channel: Channel, name: String?, state: DeliveryState) {
    val context = if (name == null) channel.name else "$channel/$name"
    val fields = if (state == DeliveryState.DEFERRED) arrayOf("-f", "state=pending", "-f", "description=$DEFERRAL") else arrayOf("-f", "state=${state.name.lowercase()}")
    gh("api", "repos/$REPO/statuses/${archive.sha}", "--silent", "-f", "context=distribution/${archive.version}/$context", *fields)
}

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
            val context = (it["context"] as String).removePrefix(prefix)
            context to when {
                state == "success" -> DeliveryState.SUCCESS
                state != "pending" -> DeliveryState.FAILED
                it["description"] == DEFERRAL -> DeliveryState.DEFERRED
                context.startsWith("Portal/") && it["description"] == "Tools Portal retry cleared" -> DeliveryState.CLEARED
                else -> DeliveryState.PENDING
            }
        }
    return DeliveryHistory(states)
}
