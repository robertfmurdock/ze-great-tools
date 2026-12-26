package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@InternalToolsApi
enum class MissingResponse { REPORT, WARN, FAIL }

@InternalToolsApi
class WorkCardRule(val field: String, onMissing: String, status: String, val reason: String, fromId: String? = null) {
    internal val response = requireNotNull(MissingResponse.entries.find { it.name.lowercase() == onMissing }) {
        "Unknown onMissing '$onMissing' for '$field'. Use report, warn or fail."
    }
    internal val selection = requireNotNull(WorkCardListStatus.entries.find { it.label == status }) {
        "Unknown status '$status' for '$field'. Use active, archived or all."
    }

    private val cutoff = fromId?.let { id ->
        val number = id.substringAfter('-').toIntOrNull()
        require(workCardId.matches(id) && number != null) { "Invalid fromId '$id'. Use a card ID such as ART-30." }
        WorkCardCutoff(id.substringBefore('-'), number)
    }

    internal fun appliesTo(card: ListedWorkCard): Boolean {
        if (selection != WorkCardListStatus.ALL && selection.label != card.status.label) return false
        return cutoff == null || (card.id.substringBefore('-') == cutoff.prefix && card.number >= cutoff.number)
    }

    init {
        require(reason.isNotBlank()) { "Set a reason for '$field'." }
    }
}

@InternalToolsApi
data class WorkCardFinding(val id: String, val path: String, val field: String, val reason: String, val response: MissingResponse) {
    val message get() = "$id — $field missing. $reason ($path)"
}

fun WorkCardLayout.checkWorkCards(fields: List<WorkCardField>, rules: List<WorkCardRule>): List<WorkCardFinding> {
    if (rules.isEmpty()) return emptyList()
    rules.forEach { rule ->
        require(fields.any { it.name == rule.field }) { "Unknown work card field '${rule.field}'." }
    }
    val selection = rules.map { it.selection }.distinct().singleOrNull() ?: WorkCardListStatus.ALL
    val cards = readCards(selection, ListingFields(fields, null))
    return orderCards(cards, CardOrder.Id) {}.flatMap { card ->
        rules.filter { rule -> rule.appliesTo(card) && card.fields[rule.field].isNullOrBlank() }
            .map { WorkCardFinding(card.id, card.path, it.field, it.reason, it.response) }
    }
}

private data class WorkCardCutoff(val prefix: String, val number: Int)

fun List<WorkCardFinding>.toJson(): String = JsonArray(map { it.json() }).toString()

private fun WorkCardFinding.json() = buildJsonObject {
    put("id", id)
    put("path", path)
    put("field", field)
    put("reason", reason)
    put("response", response.name.lowercase())
}

/** Emit the complete report before either adapter applies warning escalation or fails the command. */
fun List<WorkCardFinding>.reportFindings(json: Boolean, output: (String) -> Unit, warn: (String) -> Unit): String? {
    if (json) output(toJson())
    forEach { finding ->
        if (finding.response == MissingResponse.WARN) {
            warn(finding.message)
        } else if (!json) {
            output(finding.message)
        }
    }
    return if (any { it.response == MissingResponse.FAIL }) "Work card checks failed." else null
}
