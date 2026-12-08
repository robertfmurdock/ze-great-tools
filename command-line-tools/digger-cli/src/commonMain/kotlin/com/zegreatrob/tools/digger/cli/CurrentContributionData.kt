package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.enum
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.cli.loadHelpResource
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.json.toJsonString
import kotlinx.serialization.json.Json

class CurrentContributionData : CliktCommand() {
    private val dir by argument("git-repo")
    private val outputFile by option().default("currentContributionData.json")
    private val label by option().default("")
    private val majorRegex by option()
    private val minorRegex by option()
    private val patchRegex by option()
    private val noneRegex by option()
    private val storyIdRegex by option()
    private val easeRegex by option()
    private val tagRegex by option()
    private val format by option("--format", help = "Output format: text (writes to file, default) or json (stdout)")
        .enum<OutputFormat> { it.name.lowercase() }
        .default(OutputFormat.TEXT)

    private fun createCore(): DiggerCore {
        val conventions = readDiggerConfig(dir)
        val diggerContext = currentContext.findObject<DiggerContext>()
        val commandLogger = if (diggerContext?.showCommands == true) {
            { command: String -> echo(command, err = true) }
        } else {
            null
        }
        return DiggerCore(
            label = label.ifBlank { conventions.label ?: dir.split("/").lastOrNull() },
            gitWrapper = GitAdapter(dir, commandLogger = commandLogger),
            messageDigger = reportingInvalidPatterns {
                MessageDigger(
                    majorRegex = (majorRegex ?: conventions.majorRegex)?.let(::Regex) ?: MessageDigger.Defaults.majorRegex,
                    minorRegex = (minorRegex ?: conventions.minorRegex)?.let(::Regex) ?: MessageDigger.Defaults.minorRegex,
                    patchRegex = (patchRegex ?: conventions.patchRegex)?.let(::Regex) ?: MessageDigger.Defaults.patchRegex,
                    noneRegex = (noneRegex ?: conventions.noneRegex)?.let(::Regex) ?: MessageDigger.Defaults.noneRegex,
                    storyIdRegex = (storyIdRegex ?: conventions.storyIdRegex)?.let(::Regex) ?: MessageDigger.Defaults.storyIdRegex,
                    easeRegex = (easeRegex ?: conventions.easeRegex)?.let(::Regex) ?: MessageDigger.Defaults.easeRegex,
                )
            },
            tagRegex = (tagRegex ?: conventions.tagRegex)?.let(::Regex) ?: DiggerCore.Defaults.tagRegex,
        )
    }

    override fun help(context: Context) = """
        ${super.help(context)}

        ${loadHelpResource("help/current-contribution-data.md")}
    """.trimIndent()

    override fun run() {
        val jsonString = createCore().currentContributionData().toJsonString()
        when (format) {
            OutputFormat.JSON -> {
                val dataElement = Json.parseToJsonElement(jsonString)
                echo(successResponse(dataElement))
            }

            OutputFormat.TEXT -> {
                jsonString
                    .writeToFile(outputFile)
                    .also { echo("Data written to $outputFile") }
            }
        }
    }
}
