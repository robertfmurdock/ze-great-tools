package com.zegreatrob.tools.digger

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.digger.json.toJsonString
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import java.io.FileOutputStream

@UntrackedTask(because = "Contribution data depends on live Git history and can export to the environment")
abstract class CurrentContributionData : DefaultTask() {
    @Internal
    lateinit var diggerExtension: DiggerExtension

    @Input
    var exportToGithubEnv: Boolean = false

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    /** Not a supported API. Warnings decided at configuration time; builds can add one to exercise escalation. */
    @InternalToolsApi
    @get:Internal
    abstract val configurationWarnings: ListProperty<String>

    @TaskAction
    fun execute() {
        diggerExtension.logger = if (diggerExtension.showCommands.get()) {
            { command: String -> logger.lifecycle(command) }
        } else {
            null
        }
        val output = diggerExtension.currentContributionData(configurationWarnings.get()).toJsonString()

        val githubEnvFile = System.getenv("GITHUB_ENV")
        if (exportToGithubEnv && githubEnvFile != null) {
            FileOutputStream(githubEnvFile, true).use {
                it.write("DIGGER_CONTRIBUTION_DATA=$output\n".toByteArray())
            }
        } else {
            outputFile.get().asFile.writeText(output)
        }
    }
}
