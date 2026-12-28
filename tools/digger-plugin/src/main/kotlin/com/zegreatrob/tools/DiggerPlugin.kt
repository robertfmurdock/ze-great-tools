package com.zegreatrob.tools

import com.zegreatrob.tools.digger.AllContributionData
import com.zegreatrob.tools.digger.CurrentContributionData
import com.zegreatrob.tools.digger.DiggerExtension
import com.zegreatrob.tools.digger.DiggerGuideTask
import com.zegreatrob.tools.digger.DiggerRelease
import com.zegreatrob.tools.digger.HeadTask
import com.zegreatrob.tools.digger.guide.diggerSkill
import com.zegreatrob.tools.skills.registerToolSkill
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider

class DiggerPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.registerToolSkill("digger") { diggerSkill(gradle = true) }
        project.plugins.apply("base")
        val digger = createDiggerExtension(project)
        val exportToGithub = project.findProperty("exportToGithub")
        val diggerBuildDirectory: Provider<Directory> = project.layout.buildDirectory.dir("digger")
        project.tasks.withType(CurrentContributionData::class.java).configureEach { it.configurationWarnings.addAll(digger.configurationWarnings) }
        project.tasks.withType(AllContributionData::class.java).configureEach { it.configurationWarnings.addAll(digger.configurationWarnings) }
        project.tasks.register("diggerRelease", DiggerRelease::class.java) { task ->
            task.group = "analysis"
            task.description = "Print one release summary, its authors or its story IDs as JSON. Use --tag for an earlier release."
            task.diggerExtension = digger
            task.configurationWarnings.addAll(digger.configurationWarnings)
            task.tag.convention(digger.fileConfig.map { it.releaseTag })
            task.only.convention(digger.fileConfig.map { it.releaseOnly })
        }
        registerDiggerGuideTask(project)
        val gitHead = registerGitHeadTask(project, digger, diggerBuildDirectory)
        registerCurrentContributionDataTask(project, digger, gitHead, exportToGithub)
        registerAllContributionDataTask(project, digger, gitHead, exportToGithub)
    }

    private fun createDiggerExtension(project: Project): DiggerExtension {
        val digger = project.extensions.create("digger", DiggerExtension::class.java)
        digger.label.convention(digger.fileConfig.map { it.label ?: project.name })
        digger.workingDirectory.convention(project.rootDir)
        digger.configurationWarnings.convention(project.providers.provider { digger.decideConfigurationWarnings() })
        return digger
    }

    private fun registerDiggerGuideTask(project: Project) {
        project.tasks.register("diggerGuide", DiggerGuideTask::class.java) { task ->
            task.group = "help"
            task.description = "Explain Digger release boundaries, contributor credit and report locations."
        }
    }

    private fun registerGitHeadTask(project: Project, digger: DiggerExtension, diggerBuildDirectory: Provider<Directory>) = project.tasks.register("gitHead", HeadTask::class.java) { task ->
        task.group = "versioning"
        task.description = "Write the Git HEAD commit ID to digger/head under the build directory."
        task.diggerExtension = digger
        task.outputFile.set(diggerBuildDirectory.map { it.file("head") })
    }

    private fun registerCurrentContributionDataTask(
        project: Project,
        digger: DiggerExtension,
        gitHead: TaskProvider<HeadTask>,
        exportToGithub: Any?,
    ) {
        project.tasks.register("currentContributionData", CurrentContributionData::class.java) { task ->
            task.group = "analysis"
            val report = "digger/current.json"
            task.description = "Summarize the release at HEAD or work since the last matching tag. " +
                "Default output: $report under the build directory. See diggerGuide."
            task.diggerExtension = digger
            task.inputs.file(gitHead.flatMap { it.outputFile })
            task.outputFile.set(project.layout.buildDirectory.file(report))
            if (exportToGithub != null) {
                task.exportToGithubEnv = true
            }
        }
    }

    private fun registerAllContributionDataTask(
        project: Project,
        digger: DiggerExtension,
        gitHead: TaskProvider<HeadTask>,
        exportToGithub: Any?,
    ) {
        project.tasks.register("allContributionData", AllContributionData::class.java) { task ->
            task.group = "analysis"
            val report = "digger/all.json"
            task.description = "Summarize contributors and story IDs by release, including pending work. " +
                "Default output: $report under the build directory. See diggerGuide."
            task.diggerExtension = digger
            task.inputs.file(gitHead.flatMap { it.outputFile })
            task.outputFile.set(project.layout.buildDirectory.file(report))
            if (exportToGithub != null) {
                task.exportToGithubEnv = true
            }
        }
    }
}
