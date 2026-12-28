package com.zegreatrob.tools.digger

import com.zegreatrob.tools.InternalToolsApi
import org.gradle.api.DefaultTask
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option

@UntrackedTask(because = "Prints a release query from live Git history")
abstract class DiggerRelease : DefaultTask() {
    @get:Internal
    internal lateinit var diggerExtension: DiggerExtension

    @InternalToolsApi
    @get:Internal
    abstract val configurationWarnings: ListProperty<String>

    @get:Input
    @get:Optional
    @get:Option(option = "tag", description = "Exact release tag. Uses releaseTag when configured, otherwise the current contribution.")
    abstract val tag: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "only", description = "Choose summary, authors or stories.")
    abstract val only: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "include-commit-ids", description = "Include full commit IDs in each summary, newest first.")
    abstract val includeCommitIds: Property<Boolean>

    @TaskAction
    fun report() {
        diggerExtension.logger = if (diggerExtension.showCommands.get()) {
            { command: String -> logger.lifecycle(command) }
        } else {
            null
        }
        logger.quiet(diggerExtension.release(configurationWarnings.get(), tag.orNull, only.orNull, includeCommitIds.orNull))
    }
}
