package com.zegreatrob.tools.tagger

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.tagger.core.TaggerCore
import com.zegreatrob.tools.tagger.core.VersionRegex
import com.zegreatrob.tools.tagger.core.VersionResult
import com.zegreatrob.tools.tagger.core.WarningMessages
import com.zegreatrob.tools.tagger.core.calculateNextVersion
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.FileOutputStream

@DisableCachingByDefault(because = "Reports the version from live Git state and can append to the GitHub environment")
abstract class CalculateVersion : DefaultTask() {
    @get:Internal
    abstract val workingDirectory: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val gitDirectory: DirectoryProperty

    @get:Input
    @get:Optional
    abstract val releaseBranch: Property<String>

    @get:Input
    abstract val implicitPatch: Property<Boolean>

    @get:Input
    @get:Optional
    abstract val allowDetachedHead: Property<Boolean>

    @get:Input
    abstract val forceSnapshot: Property<Boolean>

    @get:Input
    abstract val noneRegex: Property<Regex>

    @get:Input
    abstract val patchRegex: Property<Regex>

    @get:Input
    abstract val minorRegex: Property<Regex>

    @get:Input
    abstract val majorRegex: Property<Regex>

    @get:Input
    @get:Optional
    abstract val versionRegex: Property<Regex>

    @get:Input
    @get:Optional
    abstract val revertRegex: Property<Regex>

    @get:Input
    @get:Optional
    abstract val versionRegexScope: Property<String>

    @get:Input
    abstract val exportToGithubEnv: Property<Boolean>

    @get:Input
    abstract val warningsAsErrors: Property<Boolean>

    @get:Input
    abstract val showCommands: Property<Boolean>

    @get:Input
    @get:Optional
    abstract val provenance: Property<String>

    @get:Input
    @get:Optional
    abstract val provenanceFile: Property<String>

    @InternalToolsApi
    @get:Input
    abstract val configurationWarnings: ListProperty<String>

    init {
        configurationWarnings.convention(emptyList())
    }

    @TaskAction
    fun execute() {
        if (warningsAsErrors.get()) printConfigurationWarnings()
        failIfEscalated(configurationWarnings.get())
        when (val result = calculateVersion()) {
            is VersionResult.Success -> result.outputSuccess()
            is VersionResult.Failure -> throw GradleException(result.message)
        }
    }

    /** Follows the version, which callers read first, unless the warnings replace it. */
    private fun printConfigurationWarnings() = configurationWarnings.get().forEach { logger.reportWarning(WarningMessages.line(it)) }

    private fun failIfEscalated(warnings: List<String>) {
        if (warningsAsErrors.get() && warnings.isNotEmpty()) throw GradleException(WarningMessages.escalation(warnings))
    }

    private fun resolveAllowDetachedHead(): Boolean = allowDetachedHead.orNull ?: false

    private fun calculateVersion(): VersionResult {
        val commandLogger = if (showCommands.get()) {
            { command: String -> logger.lifecycle(command) }
        } else {
            null
        }
        val core = TaggerCore(GitAdapter(workingDirectory.get().asFile.absolutePath, commandLogger = commandLogger))
        return core.calculateNextVersion(
            provenance = provenance.getOrElse(TaggerCore.Defaults.RELEASE_PROVENANCE),
            provenanceFile = provenanceFile.orNull,
            warningsAsErrors = warningsAsErrors.get(),
            reportRecord = { System.err.println("Calculation record: $it") },
            implicitPatch = implicitPatch.get(),
            versionRegex = VersionRegex(
                none = noneRegex.get(),
                patch = patchRegex.get(),
                minor = minorRegex.get(),
                major = majorRegex.get(),
                unified = versionRegex.orNull?.also { it.validateVersionRegex() },
                revertRegex = revertRegex.orNull,
                versionRegexScope = versionRegexScope.orNull,
            ),
            allowDetachedHead = resolveAllowDetachedHead(),
            forceSnapshot = forceSnapshot.get(),
            releaseBranch = releaseBranch.orNull
                ?: throw GradleException("Please configure the tagger release branch."),
        )
    }

    private fun VersionResult.Success.outputSuccess() {
        logger.quiet(version)
        if (snapshotReasons.isNotEmpty()) {
            System.err.println(snapshotReasons.joinToString(","))
        }
        printConfigurationWarnings()
        warnings.forEach { System.err.println(it) }
        val githubEnvFile = System.getenv("GITHUB_ENV")
        if (exportToGithubEnv.get() && githubEnvFile != null) {
            FileOutputStream(githubEnvFile, true).write("TAGGER_VERSION=$version".toByteArray())
        }
        failIfEscalated(warnings)
    }
}
