package com.zegreatrob.tools.archive

import com.zegreatrob.tools.DeliveryEvidence
import com.zegreatrob.tools.DeliveryState
import groovy.json.JsonSlurper

internal fun githubStatuses(version: String, pages: String): Map<Channel, DeliveryEvidence> {
    val prefix = "distribution/$version/"
    val states = statusRows(version, pages)
        .filter { it.first.startsWith(prefix) }
        .distinctBy { it.first }
        .associate { (context, state) -> context.removePrefix(prefix) to state }
    return Channel.entries.associateWith { channel ->
        DeliveryEvidence(
            states[channel.name],
            states.filterKeys { it.startsWith("$channel/") }.mapKeys { it.key.substringAfter('/') },
        )
    }
}

private fun statusRows(version: String, pages: String): List<Pair<String, DeliveryState>> {
    val response = JsonSlurper().parseText(pages)
    require(response is List<*> && response.isNotEmpty()) { "Incomplete GitHub status response for $version" }
    return response.flatMap { page ->
        require(page is List<*>) { "Incomplete GitHub status response for $version" }
        page.map { row ->
            require(row is Map<*, *>) { "Invalid GitHub status for $version" }
            val context = row["context"]
            require(context is String && context.isNotBlank()) { "Missing GitHub status context for $version" }
            context to status(version, context, row)
        }
    }
}

private fun status(version: String, context: String, row: Map<*, *>) = when (row["state"]) {
    "success" -> DeliveryState.SUCCESS

    "pending" -> when {
        row["description"] == "Deferred by Tools quota pause" -> DeliveryState.DEFERRED
        context.startsWith("distribution/$version/Portal/") && row["description"] == "Tools Portal retry cleared" -> DeliveryState.CLEARED
        else -> DeliveryState.PENDING
    }

    "failure", "error" -> DeliveryState.FAILED

    else -> throw IllegalArgumentException("Invalid GitHub status for $context")
}
