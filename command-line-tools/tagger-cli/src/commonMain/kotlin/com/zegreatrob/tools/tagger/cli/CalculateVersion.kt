package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.check
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.boolean
import com.github.ajalt.clikt.parameters.types.enum
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.cli.loadHelpResource
import com.zegreatrob.tools.tagger.core.SnapshotReason
import com.zegreatrob.tools.tagger.core.TagWarnings
import com.zegreatrob.tools.tagger.core.TaggerCore
import com.zegreatrob.tools.tagger.core.VersionRegex
import com.zegreatrob.tools.tagger.core.VersionResult
import com.zegreatrob.tools.tagger.core.calculateNextVersion

enum class OutputFormat {
    TEXT,
    JSON,
}

class CalculateVersion internal constructor(
    private val additionalWarnings: List<String>,
) : CliktCommand() {
    constructor() : this(emptyList())

    init {
        context {
            valueSources(
                taggerFileSource { gitRepoArgument ?: gitRepoOption },
                conventionFileSource { gitRepoArgument ?: gitRepoOption },
            )
        }
    }

    override fun help(context: Context) = "${loadHelpResource("help/calculate-version.md")}\n\n${configFileHelpSuffix()}".trim()

    private val gitRepoArgument by argument("git-repo").optional()
    private val gitRepoOption by option("--git-repo", envvar = "PWD")
    private val workingDirectory get() = gitRepoArgument ?: gitRepoOption ?: throw CliktError("No target directory")
    private val implicitPatch by option(
        help = "Automatically bump patch version when no version-tagged commits exist since last release.",
    ).boolean().default(true)
    private val allowDetachedHeadOption by option(
        "--allow-detached-head",
        help = "Allow version calculation in detached HEAD state. Detached HEAD is blocked by default as it can produce unreliable version calculations.",
    ).boolean()
    private val allowDetachedHead get() = allowDetachedHeadOption ?: false
    private val forceSnapshot by option(
        help = "Force -SNAPSHOT suffix on version, overriding normal release conditions. Use for testing or CI workflows that require snapshot versions.",
    ).boolean().default(false)
    private val releaseBranch by option(
        help = "Specify release branch name. Versions are release versions only on this branch; other branches produce -SNAPSHOT versions.",
    )
    private val format by option(
        "--format",
        help = "Use json for structured data with version, snapshot status, and diagnostic flags.",
    ).enum<OutputFormat> { it.name.lowercase() }
        .default(OutputFormat.TEXT, defaultForHelp = "text")
    private val provenance by option("--provenance")
    private val configurationWarnings get() = TagWarnings.forCalculation(provenance) + additionalWarnings
    private val provenanceFile by option("--provenance-file")
    private val warningsAsErrors by option().boolean().default(false)
    private val majorRegex by option().default(VersionRegex.Defaults.major.pattern)
    private val minorRegex by option().default(VersionRegex.Defaults.minor.pattern)
    private val patchRegex by option().default(VersionRegex.Defaults.patch.pattern)
    private val noneRegex by option().default(VersionRegex.Defaults.none.pattern)
    private val revertRegex by option(help = "Match revert messages with a named commitId group (disabled by default).")
    private val versionRegexScope by option(help = "Input to versionRegex: subject (default) or fullMessage.")
    private val versionRegex by option().check(
        message = VersionRegex.MISSING_GROUP_ERROR,
        validator = VersionRegex.Companion::containsAllGroups,
    )

    override fun run() {
        if (warningsAsErrors) printWarnings(configurationWarnings)
        failIfEscalated(configurationWarnings, warningsAsErrors, format)
        val taggerContext = currentContext.findObject<TaggerContext>()
        val commandLogger = if (taggerContext?.showCommands == true) {
            { command: String -> echo(command, err = true) }
        } else {
            null
        }
        var saved: String? = null
        val result = TaggerCore(GitAdapter(workingDirectory, commandLogger = commandLogger))
            .calculateNextVersion(
                provenance = provenance ?: TaggerCore.Defaults.RELEASE_PROVENANCE,
                provenanceFile = provenanceFile,
                warningsAsErrors = warningsAsErrors,
                reportRecord = { saved = it },
                implicitPatch = implicitPatch,
                allowDetachedHead = allowDetachedHead,
                versionRegex = buildVersionRegex(),
                forceSnapshot = forceSnapshot,
                releaseBranch = releaseBranch ?: "",
            )
        saved?.let { echo("Calculation record: $it", err = true) }
        handleResult(result, saved)
    }

    private fun handleResult(result: VersionResult, saved: String?) {
        when (result) {
            is VersionResult.Success -> handleSuccess(result, saved)
            is VersionResult.Failure -> handleFailure(result)
        }
    }

    private fun handleSuccess(result: VersionResult.Success, saved: String?) {
        when (format) {
            OutputFormat.JSON -> handleSuccessJson(result, saved)
            OutputFormat.TEXT -> handleSuccessText(result)
        }
    }

    private fun handleSuccessJson(result: VersionResult.Success, saved: String?) {
        failIfEscalated(result.warnings, warningsAsErrors, format)
        outputJson(saved, version = result.version, snapshotReasons = result.snapshotReasons, warnings = configurationWarnings + result.warnings)
    }

    private fun handleSuccessText(result: VersionResult.Success) {
        output(message = result.version, errorMessage = result.snapshotReasons, warnings = result.warnings)
        failIfEscalated(result.warnings, warningsAsErrors, format)
    }

    private fun handleFailure(result: VersionResult.Failure) {
        when (format) {
            OutputFormat.JSON -> handleFailureJson(result)
            OutputFormat.TEXT -> handleFailureText(result)
        }
    }

    private fun handleFailureJson(result: VersionResult.Failure) {
        echo(errorResponse(result.message, "CONFIGURATION_ERROR"))
        throw CliktError("", printError = false, statusCode = 1)
    }

    private fun handleFailureText(result: VersionResult.Failure): Unit = throw CliktError(result.message)

    private fun output(
        message: String,
        errorMessage: List<SnapshotReason>,
        warnings: List<String>,
    ) {
        echo(message)
        if (errorMessage.isNotEmpty()) {
            errorMessage.forEach { echo(formatSnapshotReason(it), err = true) }
        }
        printWarnings(configurationWarnings)
        warnings.forEach { echo(it, err = true) }
    }

    private fun formatSnapshotReason(reason: SnapshotReason) = "${reason.name} - ${reason.message}"

    private fun outputJson(
        saved: String?,
        version: String,
        snapshotReasons: List<SnapshotReason>,
        warnings: List<String>,
    ) {
        val isSnapshot = version.endsWith("-SNAPSHOT")
        val jsonOutput = versionSuccessResponse(
            VersionData(
                provenanceFile = saved,
                version = version,
                snapshot = isSnapshot,
                snapshotReasons = snapshotReasons.map { it.toString() },
                warnings = warnings,
            ),
        )
        echo(jsonOutput)
    }

    private fun parseRevertRegex(pattern: String) = try {
        Regex(pattern)
    } catch (error: Throwable) {
        throw CliktError("Invalid revertRegex: ${error.message}")
    }

    private fun buildVersionRegex() = try {
        VersionRegex(
            none = Regex(noneRegex),
            patch = Regex(patchRegex),
            minor = Regex(minorRegex),
            major = Regex(majorRegex),
            unified = versionRegex?.let(::Regex),
            revertRegex = revertRegex?.let(::parseRevertRegex),
            versionRegexScope = versionRegexScope,
        )
    } catch (exception: IllegalArgumentException) {
        throw CliktError(exception.message)
    }
}
