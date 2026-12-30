package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.boolean
import com.github.ajalt.clikt.parameters.types.enum
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.cli.loadHelpResource
import com.zegreatrob.tools.tagger.core.TagResult
import com.zegreatrob.tools.tagger.core.TagWarnings
import com.zegreatrob.tools.tagger.core.TaggerCore
import com.zegreatrob.tools.tagger.core.tag
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class Tag internal constructor(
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

    override fun help(context: Context) = "${loadHelpResource("help/tag.md")}\n\n${configFileHelpSuffix()}".trim()

    private val gitRepoArgument by argument("git-repo").optional()
    private val gitRepoOption by option("--git-repo", envvar = "PWD")
    private val workingDirectory get() = gitRepoArgument ?: gitRepoOption ?: throw CliktError("No target directory")
    private val releaseBranch by option(
        help = "Release branch name. Required unless provided in .tagger config file.",
    ).required()
    private val version: String by option("--version", help = "Version to tag (required)").required()
    private val userName: String? by option()
    private val userEmail: String? by option()
    private val allowDetachedHead by option("--allow-detached-head").boolean().default(false)
    private val provenance by option("--provenance")
    private val provenanceFile by option("--provenance-file")
    private val pushScope by option("--push-scope", help = "Push all local tags (all, default) or only the new tag (requested).")
    private val dryRun by option("--dry-run").boolean().default(false)
    private val conflictSetting by option(
        "--fail-on-tag-conflict",
        help = "Fail a release if HEAD has another tag but lacks the requested tag.",
    ).boolean()
    private val failOnTagConflict get() = conflictSetting ?: TaggerCore.Defaults.FAIL_ON_TAG_CONFLICT
    private val warningsAsErrors by option().boolean().default(false)
    private val format by option("--format", help = "Output format for result")
        .enum<OutputFormat> { it.name.lowercase() }
        .default(OutputFormat.TEXT, defaultForHelp = "text")

    override fun run() {
        report(TagWarnings.forConfiguration(pushScope, provenance, conflictSetting) + additionalWarnings)
        val gitAdapter = GitAdapter(workingDirectory, commandLogger = commandLogger())
        handle(tag(gitAdapter))
    }

    private fun report(warnings: List<String>) {
        printWarnings(warnings)
        failIfEscalated(warnings, warningsAsErrors, format)
    }

    private fun commandLogger(): ((String) -> Unit)? = if (currentContext.findObject<TaggerContext>()?.showCommands == true) {
        { command: String -> echo(command, err = true) }
    } else {
        null
    }

    private fun tag(gitAdapter: GitAdapter) = TaggerCore(gitAdapter)
        .tag(
            version,
            releaseBranch,
            userName,
            userEmail,
            allowDetachedHead,
            provenance ?: TaggerCore.Defaults.RELEASE_PROVENANCE,
            provenanceFile,
            pushScope,
            dryRun = dryRun,
            failOnTagConflict = failOnTagConflict,
        )

    private fun handle(result: TagResult) = when (result) {
        is TagResult.Preview -> echo("${result.message}\n(no changes made)")
        TagResult.Success -> handleSuccess()
        is TagResult.Warning -> handleWarning(result.message)
        is TagResult.Failure -> handleFailure(result.message)
    }

    private fun handleSuccess() = when (format) {
        OutputFormat.JSON -> echo(tagSuccessResponse(TagData(tag = version)))
        OutputFormat.TEXT -> echo("Success!")
    }

    private fun handleWarning(message: String) = when (format) {
        OutputFormat.JSON -> if (failOnTagConflict && !warningsAsErrors) {
            echo(
                buildJsonObject {
                    put("status", "skipped")
                    put("reason", message)
                },
            )
        } else {
            echo(errorResponse(message, "TAG_ERROR"))
            throw silentError(if (warningsAsErrors) 1 else 0)
        }

        OutputFormat.TEXT -> if (warningsAsErrors) throw CliktError(message) else echo(message, err = true)
    }

    private fun handleFailure(message: String): Nothing = when (format) {
        OutputFormat.JSON -> {
            echo(errorResponse(message, "TAG_ERROR"))
            throw silentError(1)
        }

        OutputFormat.TEXT -> throw CliktError(message)
    }

    private fun silentError(statusCode: Int) = CliktError("", printError = false, statusCode = statusCode)
}
