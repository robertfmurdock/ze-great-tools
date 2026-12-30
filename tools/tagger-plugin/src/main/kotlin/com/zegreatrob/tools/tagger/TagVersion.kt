package com.zegreatrob.tools.tagger

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.tagger.core.TagResult
import com.zegreatrob.tools.tagger.core.TaggerCore
import com.zegreatrob.tools.tagger.core.WarningMessages
import com.zegreatrob.tools.tagger.core.tag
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

@DisableCachingByDefault(because = "Creates and pushes a Git tag")
abstract class TagVersion : DefaultTask() {
    @get:Internal
    abstract val workingDirectory: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val gitDirectory: DirectoryProperty

    @get:Input
    @get:Optional
    abstract val releaseBranch: Property<String>

    @get:Input
    @get:Optional
    abstract val userName: Property<String>

    @get:Input
    @get:Optional
    abstract val userEmail: Property<String>

    @get:Input
    abstract val warningsAsErrors: Property<Boolean>

    @get:Input
    @get:Optional
    abstract val allowDetachedHead: Property<Boolean>

    @get:Input
    abstract val showCommands: Property<Boolean>

    @get:Input
    @get:Optional
    abstract val pushScope: Property<String>

    @get:Input
    @get:Optional
    abstract val failOnTagConflict: Property<Boolean>

    @get:Input
    @get:Optional
    abstract val provenance: Property<String>

    @get:Input
    @get:Optional
    abstract val provenanceFile: Property<String>

    @InternalToolsApi
    @get:Input
    abstract val configurationWarnings: ListProperty<String>

    /** Legacy eager assignment. Prefer versionProperty.set(provider) for lazy configuration. */
    @get:Internal
    lateinit var version: String

    @get:Input
    val versionProperty: Property<String> = project.objects.property(String::class.java)
        .convention(project.provider { version })

    @TaskAction
    fun execute() {
        report(configurationWarnings.get())
        handle(tag())
    }

    private fun report(warnings: List<String>) {
        if (warnings.isEmpty()) return
        warnings.forEach { logger.reportWarning(WarningMessages.line(it)) }
        if (warningsAsErrors.get()) throw GradleException(WarningMessages.escalation(warnings))
    }

    private fun commandLogger(): ((String) -> Unit)? = if (showCommands.get()) {
        { command: String -> logger.lifecycle(command) }
    } else {
        null
    }

    private fun tag() = TaggerCore(
        GitAdapter(workingDirectory.get().asFile.absolutePath, commandLogger = commandLogger()),
    ).tag(
        versionProperty.get(),
        releaseBranch.orNull,
        userName.orNull,
        userEmail.orNull,
        allowDetachedHead.getOrElse(false),
        provenance.getOrElse(TaggerCore.Defaults.RELEASE_PROVENANCE),
        provenanceFile.orNull,
        pushScope.orNull,
        failOnTagConflict = failOnTagConflict.getOrElse(TaggerCore.Defaults.FAIL_ON_TAG_CONFLICT),
    )

    private fun handle(result: TagResult) {
        when (result) {
            is TagResult.Preview -> logger.lifecycle(result.message)

            TagResult.Success -> {}

            is TagResult.Warning -> if (warningsAsErrors.get()) {
                throw GradleException(result.message)
            } else {
                logger.reportWarning(result.message)
            }

            is TagResult.Failure -> throw GradleException(result.message)
        }
    }
}
