package com.zegreatrob.tools.digger

import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.core.WarningsEscalated
import com.zegreatrob.tools.digger.core.reportWarnings
import com.zegreatrob.tools.digger.json.ConventionFileException
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.loadDiggerConfig
import com.zegreatrob.tools.digger.json.releaseJson
import com.zegreatrob.tools.digger.json.toConventionRegex
import org.gradle.api.GradleException
import org.gradle.api.logging.Logging
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import java.io.File

open class DiggerExtension(private val objectFactory: ObjectFactory) {
    @Input
    var label: Property<String> = objectFactory.property(String::class.java)

    @Input
    var workingDirectory: Property<File> = objectFactory.property(File::class.java)

    internal val fileConfig = workingDirectory.map { directory ->
        reportedToGradle { loadDiggerConfig { fileName -> File(directory, fileName).takeIf(File::isFile)?.readText() } }
    }

    @Input
    var majorRegex: Property<Regex> = regexProperty("majorRegex", MessageDigger.Defaults.majorRegex) { it.majorRegex }

    @Input
    var minorRegex: Property<Regex> = regexProperty("minorRegex", MessageDigger.Defaults.minorRegex) { it.minorRegex }

    @Input
    var patchRegex: Property<Regex> = regexProperty("patchRegex", MessageDigger.Defaults.patchRegex) { it.patchRegex }

    @Input
    var noneRegex: Property<Regex> = regexProperty("noneRegex", MessageDigger.Defaults.noneRegex) { it.noneRegex }

    @Optional
    @Input
    val versionRegexScope: Property<String> = objectFactory.property(String::class.java)
        .convention(fileConfig.map { it.versionRegexScope })

    @Optional
    @Input
    val revertRegex: Property<Regex> = objectFactory.property(Regex::class.java)
        .convention(fileConfig.map { reportedToGradle { it.revertRegex?.toConventionRegex("revertRegex") } })

    @Optional
    @Input
    val versionRegex: Property<Regex> = objectFactory.property(Regex::class.java)
        .convention(fileConfig.map { reportedToGradle { it.versionRegex?.toConventionRegex("versionRegex") } })

    @Input
    var storyIdRegex: Property<Regex> = regexProperty("storyIdRegex", MessageDigger.Defaults.storyIdRegex) { it.storyIdRegex }

    @Input
    var easeRegex: Property<Regex> = regexProperty("easeRegex", MessageDigger.Defaults.easeRegex) { it.easeRegex }

    @Input
    var tagRegex: Property<Regex> = regexProperty("tagRegex", DiggerCore.Defaults.tagRegex) { it.tagRegex }

    @Input
    val annotatedTagsOnly: Property<Boolean> = objectFactory.property(Boolean::class.java)
        .convention(fileConfig.map { it.annotatedTagsOnly ?: DiggerCore.Defaults.ANNOTATED_TAGS_ONLY })

    private val freshTagsDefault = ConventionUse()

    @Input
    val requireFreshTags: Property<Boolean> = objectFactory.property(Boolean::class.java)
        .convention(fileConfig.map { it.requireFreshTags ?: freshTagsDefault.default(DiggerCore.Defaults.REQUIRE_FRESH_TAGS) })

    @Input
    val includeCommitIds: Property<Boolean> = objectFactory.property(Boolean::class.java)
        .convention(fileConfig.map { it.includeCommitIds ?: false })

    @Input
    val warningsAsErrors: Property<Boolean> = objectFactory.property(Boolean::class.java)
        .convention(fileConfig.map { it.warningsAsErrors ?: false })

    @Optional
    @Input
    val tagRemote: Property<String> = objectFactory.property(String::class.java)
        .convention(fileConfig.map { it.tagRemote })

    @Input
    val showCommands: Property<Boolean> = objectFactory.property(Boolean::class.java).convention(false)

    var logger: ((String) -> Unit)? = null

    private val gitWrapper
        get() = GitAdapter(
            workingDirectory = workingDirectory.get().absolutePath,
            commandLogger = if (showCommands.get()) logger else null,
        )

    /** Warnings decided by configuration alone. A property, so the configuration cache stores the decision with this extension. */
    internal val configurationWarnings: ListProperty<String> = objectFactory.listProperty(String::class.java)

    internal fun decideConfigurationWarnings(): List<String> = listOfNotNull(
        DiggerCore.FRESH_TAGS_DEFAULT_CHANGE.takeIf { freshTagsDefault.wasUsedAfterResolving { requireFreshTags.get() } },
    )

    private fun core(warn: (String) -> Unit, collectIds: Boolean?) = DiggerCore(
        label = label.get().ifBlank { null },
        tagRegex = tagRegex.get(),
        annotatedTagsOnly = annotatedTagsOnly.get(),
        requireFreshTags = requireFreshTags.get(),
        tagRemote = tagRemote.orNull,
        includeCommitIds = collectIds ?: includeCommitIds.get(),
        gitWrapper = gitWrapper,
        warn = warn,
        messageDigger = MessageDigger(
            majorRegex = majorRegex.get(),
            minorRegex = minorRegex.get(),
            patchRegex = patchRegex.get(),
            noneRegex = noneRegex.get(),
            storyIdRegex = storyIdRegex.get(),
            easeRegex = easeRegex.get(),
            versionRegex = versionRegex.orNull,
            revertRegex = revertRegex.orNull,
            versionRegexScope = versionRegexScope.orNull,
        ),
    )

    private fun regexProperty(settingName: String, default: Regex, fromFile: (DiggerConfig) -> String?) = objectFactory
        .property(Regex::class.java)
        .convention(fileConfig.map { reportedToGradle { fromFile(it).toConventionRegex(settingName, default) } })

    private fun <T> reportedToGradle(load: () -> T): T = try {
        load()
    } catch (exception: ConventionFileException) {
        throw GradleException(exception.message ?: "", exception)
    }

    fun allContributionData() = allContributionData(configurationWarnings.get())

    fun currentContributionData() = currentContributionData(configurationWarnings.get())

    internal fun allContributionData(configurationWarnings: List<String>, collectIds: Boolean? = null) = reporting(configurationWarnings) { warn ->
        core(warn, collectIds).allContributionData()
    }

    internal fun currentContributionData(configurationWarnings: List<String>, collectIds: Boolean? = null) = reporting(configurationWarnings) { warn ->
        core(warn, collectIds).currentContributionData()
    }

    internal fun release(configurationWarnings: List<String>, tag: String?, only: String?, collectIds: Boolean?) = reporting(configurationWarnings) { warn ->
        core(warn, collectIds).releaseJson(tag, only)
    }

    fun headId(): String = gitWrapper.headCommitId()

    /** The extension's one warning channel: configuration warnings first, then those the report raises. */
    private fun <T> reporting(configurationWarnings: List<String>, report: (warn: (String) -> Unit) -> T): T = try {
        reportWarnings(warningsAsErrors.get(), emit = ::logWarning) { warn ->
            configurationWarnings.forEach(warn)
            report(warn)
        }
    } catch (escalated: WarningsEscalated) {
        throw GradleException(escalated.message.orEmpty(), escalated)
    }

    private fun logWarning(line: String) {
        val logger = Logging.getLogger(DiggerExtension::class.java)
        // Quiet runs hide warn. Error is the level Gradle sends to stderr, which keeps stdout for the result.
        if (logger.isWarnEnabled) logger.warn(line) else logger.error(line)
    }
}
