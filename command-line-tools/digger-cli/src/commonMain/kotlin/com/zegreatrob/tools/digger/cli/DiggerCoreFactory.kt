package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.json.ConventionFileException
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.loadDiggerConfig
import com.zegreatrob.tools.digger.json.orElse
import com.zegreatrob.tools.digger.json.toConventionRegex

internal fun loadConfig(directory: String, options: DiggerConfig): DiggerConfig = reportingErrors {
    options.orElse(loadDiggerConfig { fileName -> readFromFile("$directory/$fileName") })
}

internal fun CliktCommand.createDiggerCore(directory: String, config: DiggerConfig, warn: (String) -> Unit): DiggerCore = reportingErrors {
    DiggerCore(
        label = config.label ?: directory.split("/").lastOrNull(),
        tagRegex = config.tagRegex.toConventionRegex("tagRegex", DiggerCore.Defaults.tagRegex),
        gitWrapper = GitAdapter(directory, commandLogger = commandLogger()),
        annotatedTagsOnly = config.annotatedTagsOnly ?: DiggerCore.Defaults.ANNOTATED_TAGS_ONLY,
        requireFreshTags = config.requireFreshTags,
        tagRemote = config.tagRemote,
        includeCommitIds = config.includeCommitIds ?: false,
        messageDigger = config.messageDigger(),
        warn = warn,
    )
}

private fun DiggerConfig.messageDigger() = MessageDigger(
    majorRegex = majorRegex.toConventionRegex("majorRegex", MessageDigger.Defaults.majorRegex),
    minorRegex = minorRegex.toConventionRegex("minorRegex", MessageDigger.Defaults.minorRegex),
    patchRegex = patchRegex.toConventionRegex("patchRegex", MessageDigger.Defaults.patchRegex),
    noneRegex = noneRegex.toConventionRegex("noneRegex", MessageDigger.Defaults.noneRegex),
    storyIdRegex = storyIdRegex.toConventionRegex("storyIdRegex", MessageDigger.Defaults.storyIdRegex),
    easeRegex = easeRegex.toConventionRegex("easeRegex", MessageDigger.Defaults.easeRegex),
    versionRegex = versionRegex?.toConventionRegex("versionRegex"),
    revertRegex = revertRegex?.toConventionRegex("revertRegex"),
    versionRegexScope = versionRegexScope,
)

private fun CliktCommand.commandLogger(): ((String) -> Unit)? = if (currentContext.findObject<DiggerContext>()?.showCommands == true) {
    { command: String -> echo(command, err = true) }
} else {
    null
}

private fun <T> reportingErrors(build: () -> T): T = try {
    build()
} catch (exception: ConventionFileException) {
    throw CliktError(exception.message)
} catch (exception: RuntimeException) {
    throw CliktError(exception.message)
}
