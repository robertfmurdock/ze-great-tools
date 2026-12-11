package com.zegreatrob.tools.workcards

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option

@UntrackedTask(because = "The task prints to the console")
abstract class NextWorkCardTask : DefaultTask() {
    @get:Input
    @get:Option(option = "prefix", description = "ASCII-letter card prefix")
    abstract val prefix: Property<String>

    @get:Internal abstract val workspace: DirectoryProperty

    @get:Input abstract val activeDirectory: Property<String>

    @get:Input abstract val archivedDirectory: Property<String>

    @TaskAction fun suggest() {
        logger.quiet(
            WorkCardLayout(workspace.get().asFile, activeDirectory.get(), archivedDirectory.get())
                .suggestNextWorkCardId(prefix.get()),
        )
    }
}
