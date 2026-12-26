package com.zegreatrob.tools.workcards.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.optionalValue
import com.github.ajalt.clikt.parameters.types.boolean
import com.zegreatrob.tools.workcards.WorkCardLayout
import com.zegreatrob.tools.workcards.WorkCardRule
import com.zegreatrob.tools.workcards.absoluteNormalized
import com.zegreatrob.tools.workcards.checkWorkCards
import com.zegreatrob.tools.workcards.reportFindings
import kotlinx.serialization.Serializable

private const val RULE_GUIDE = """Example: {"field":"size","onMissing":"report","status":"active","reason":"Estimate before starting."}"""

internal class CheckWorkCards : WorkCardsCommand("check") {
    override fun help(context: Context) = "Check for missing work card fields using the configured rules."

    init {
        context { valueSources(SettingsFileSource { workspace }) }
    }

    private val workspace by workspaceOption()
    private val activeDirectory by activeDirectoryOption()
    private val archivedDirectory by archivedDirectoryOption()
    private val fields by rawFieldOption().multiple()
    private val rules by option("--rule", valueSourceKey = "rules", help = "Repeat for each rule. $RULE_GUIDE").multiple()
    private val json by option("--json", help = "Print all findings as a JSON array, including on failure.").boolean().optionalValue(true)

    override fun run() {
        val findings = try {
            if (rules.isEmpty()) {
                emptyList()
            } else {
                WorkCardLayout(workspace.absoluteNormalized(), activeDirectory, archivedDirectory)
                    .checkWorkCards(fields.map(::decodeField), rules.map(::decodeRule))
            }
        } catch (failure: IllegalArgumentException) {
            throw CliktError(failure.message.orEmpty(), statusCode = 1)
        }
        val failure = findings.reportFindings(json == true, { echo(it) }, ::warn)
        reportWarnings()
        failure?.let { throw CliktError(it, statusCode = 1) }
    }
}

private fun decodeRule(text: String) = decodeSetting(text, RuleSetting.serializer(), "rule", RULE_GUIDE).run {
    WorkCardRule(field, onMissing, status, reason, fromId)
}

@Serializable
private data class RuleSetting(val field: String, val onMissing: String, val status: String, val reason: String, val fromId: String? = null)
