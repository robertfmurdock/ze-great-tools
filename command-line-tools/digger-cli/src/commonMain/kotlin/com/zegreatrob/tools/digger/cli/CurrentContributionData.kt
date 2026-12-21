package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.switch
import com.github.ajalt.clikt.parameters.types.enum
import com.zegreatrob.tools.cli.loadHelpResource
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.json.DiggerConfig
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
    private val revertRegex by option(help = "Match revert messages with a named commitId group (disabled by default).")
    private val versionRegexScope by option(help = "Input to versionRegex: subject (default) or fullMessage.")
    private val versionRegex by option()
    private val storyIdRegex by option()
    private val easeRegex by option()
    private val tagRegex by option()
    private val annotatedTagsOnly by option(help = "Use only annotated release tags.")
        .switch("--annotated-tags-only" to true, "--no-annotated-tags-only" to false)
    private val requireFreshTags by option(help = "Verify release tags against the publisher before reporting.")
        .switch("--require-fresh-tags" to true, "--no-require-fresh-tags" to false)
    private val tagRemote by option(help = "Configured Git remote to verify when fresh tags are required.")
    private val format by option("--format", help = "Output format: text (writes to file, default) or json (stdout)")
        .enum<OutputFormat> { it.name.lowercase() }
        .default(OutputFormat.TEXT)

    private fun createCore() = createDiggerCore(
        directory = dir,
        options = DiggerConfig(
            majorRegex = majorRegex,
            minorRegex = minorRegex,
            patchRegex = patchRegex,
            noneRegex = noneRegex,
            versionRegex = versionRegex,
            revertRegex = revertRegex,
            versionRegexScope = versionRegexScope,
            storyIdRegex = storyIdRegex,
            easeRegex = easeRegex,
            tagRegex = tagRegex,
            annotatedTagsOnly = annotatedTagsOnly,
            requireFreshTags = requireFreshTags,
            tagRemote = tagRemote,
            label = label.ifBlank { null },
        ),
    )

    override fun help(context: Context) = """
        ${super.help(context)}

        ${loadHelpResource("help/current-contribution-data.md")}
    """.trimIndent()

    override fun run() {
        val jsonString = report(format) { createCore().currentContributionData().toJsonString() }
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
