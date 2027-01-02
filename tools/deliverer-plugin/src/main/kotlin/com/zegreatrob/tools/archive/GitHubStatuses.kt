package com.zegreatrob.tools.archive

import com.zegreatrob.tools.DeliveryEvidence
import com.zegreatrob.tools.DeliveryState
import groovy.json.JsonSlurper

internal fun selectiveStatuses(version: String, pages: String) = states(version, pages, "Awaiting first submission")

internal fun githubStatuses(version: String, pages: String): Map<Channel, DeliveryEvidence> {
    val states = states(version, pages, "Deferred by Tools quota pause")
    return Channel.entries.associateWith { channel ->
        DeliveryEvidence(
            states[channel.name],
            states.filterKeys { it.startsWith("$channel/") }.mapKeys { it.key.substringAfter('/') },
        )
    }
}

private fun states(version: String, pages: String, deferred: String): Map<String, DeliveryState> {
    val prefix = "distribution/$version/"
    return statusRows(version, pages, deferred)
        .filter { it.first.startsWith(prefix) }
        .distinctBy { it.first }
        .associate { (context, state) -> context.removePrefix(prefix) to state }
}

private fun statusRows(version: String, pages: String, deferred: String): List<Pair<String, DeliveryState>> {
    val response = JsonSlurper().parseText(pages)
    require(response is List<*> && response.isNotEmpty()) { "Incomplete GitHub status response for $version" }
    return response.flatMap { page ->
        require(page is List<*>) { "Incomplete GitHub status response for $version" }
        page.map { row ->
            require(row is Map<*, *>) { "Invalid GitHub status for $version" }
            val context = row["context"]
            require(context is String && context.isNotBlank()) { "Missing GitHub status context for $version" }
            context to status(version, context, row, deferred)
        }
    }
}

private fun status(version: String, context: String, row: Map<*, *>, deferred: String) = when (row["state"]) {
    "success" -> DeliveryState.SUCCESS

    "pending" -> when {
        row["description"] == deferred -> DeliveryState.DEFERRED
        context.startsWith("distribution/$version/Portal/") && row["description"] == "Tools Portal retry cleared" -> DeliveryState.CLEARED
        else -> DeliveryState.PENDING
    }

    "failure", "error" -> DeliveryState.FAILED

    else -> throw IllegalArgumentException("Invalid GitHub status for $context")
}
