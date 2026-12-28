package com.zegreatrob.tools

import com.zegreatrob.tools.skills.registerToolSkill
import com.zegreatrob.tools.tagger.CalculateVersion
import com.zegreatrob.tools.tagger.CommitReport
import com.zegreatrob.tools.tagger.GithubAssetsTask
import com.zegreatrob.tools.tagger.GithubReleaseCreateArguments
import com.zegreatrob.tools.tagger.GithubReleaseUploadArguments
import com.zegreatrob.tools.tagger.PreviousVersion
import com.zegreatrob.tools.tagger.ReleaseVersion
import com.zegreatrob.tools.tagger.TagVersion
import com.zegreatrob.tools.tagger.TaggerExtension
import com.zegreatrob.tools.tagger.TaggerGuideTask
import com.zegreatrob.tools.tagger.ValidateGithubReleaseAssets
import com.zegreatrob.tools.tagger.core.TagWarnings
import com.zegreatrob.tools.tagger.guide.taggerSkill
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Exec

class TaggerPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.registerToolSkill("tagger") { taggerSkill(gradle = true) }
        project.plugins.apply("base")
        val tagger = createTaggerExtension(project)
        val exportToGithub = project.findProperty("exportToGithub")
        tagger.releaseVersion.convention(project.provider { project.version.toString() })
        tagger.snapshotProject.convention(project.provider { project.version.toString().contains("SNAPSHOT") })
        if (tagger.snapshotProject.get()) tagger.snapshotProject.set(true)
        registerVersioningTasks(project, tagger, exportToGithub)
        val tag = registerTagTask(project, tagger)
        val version = project.provider {
            val input = tag.get().versionProperty
            input.finalizeValue()
            input.get()
        }
        val githubTasks = registerGithubTasks(project, tagger, tag, version)
        project.tasks.named("githubRelease").configure { task ->
            task.mustRunAfter(
                project.provider {
                    listOf("closeAndReleaseSonatypeStagingRepository", "jsPublish", "publishPlugins")
                        .flatMap { taskName -> project.getTasksByName(taskName, true) }
                },
            )
        }
        registerReleaseTask(project, tagger, tag, githubTasks.release, githubTasks.upload, githubTasks.publish, version)
        project.tasks.named("githubRelease").configure { task ->
            task.mustRunAfter(project.tasks.named("release"))
        }
    }

    private fun registerVersioningTasks(project: Project, tagger: TaggerExtension, exportToGithub: Any?) {
        registerTaggerGuideTask(project)
        registerPreviousVersionTask(project, tagger)
        registerCalculateVersionTask(project, tagger, exportToGithub)
        registerCommitReportTask(project, tagger)
    }

    private data class GithubTasks(val release: Any, val upload: Any, val publish: Any)

    private fun registerGithubTasks(
        project: Project,
        tagger: TaggerExtension,
        tag: Any,
        version: Provider<String>,
    ): GithubTasks {
        val validateAssets = registerValidateGithubReleaseAssetsTask(project, tagger, version)
        val release = registerGithubReleaseTask(project, tagger, tag, version)
        val upload = registerGithubReleaseUploadTask(project, tagger, release, validateAssets, version)
        val publish = registerGithubReleasePublishTask(project, tagger, upload, version)
        return GithubTasks(release, upload, publish)
    }

    private fun createTaggerExtension(project: Project): TaggerExtension {
        val tagger = project.extensions.create("tagger", TaggerExtension::class.java, project.objects)
        tagger.workingDirectory.convention(project.layout.projectDirectory)
        project.findProperty("taggerForceSnapshot")
            ?.toString()
            ?.toBooleanStrictOrNull()
            ?.let { tagger.forceSnapshot.set(it) }
        return tagger
    }

    private fun registerTaggerGuideTask(project: Project) {
        project.tasks.register("taggerGuide", TaggerGuideTask::class.java) { task ->
            task.group = "help"
            task.description = "Explain how Tagger calculates versions and when it can create a release tag."
        }
    }

    private fun registerPreviousVersionTask(project: Project, tagger: TaggerExtension) {
        project.tasks.register("previousVersion", PreviousVersion::class.java) { task ->
            task.group = "versioning"
            task.description = "Read-only: report the most recent tagged version"
            task.workingDirectory.set(tagger.workingDirectory)
            task.gitDirectory.set(tagger.gitDirectory)
            task.showCommands.set(tagger.showCommands)
        }
    }

    private fun registerCalculateVersionTask(project: Project, tagger: TaggerExtension, exportToGithub: Any?) {
        project.tasks.register("calculateVersion", CalculateVersion::class.java) { task ->
            task.group = "versioning"
            task.description = "Calculate next version from commit history without tagging. Check snapshot == false before tagging."
            task.workingDirectory.set(tagger.workingDirectory)
            task.gitDirectory.set(tagger.gitDirectory)
            task.releaseBranch.set(tagger.releaseBranchProperty)
            task.implicitPatch.set(tagger.implicitPatch)
            tagger.allowDetachedHeadProperty.orNull?.let { task.allowDetachedHead.set(it) }
            task.forceSnapshot.set(tagger.forceSnapshot)
            task.versionRegex.set(tagger.versionRegex)
            task.revertRegex.set(tagger.revertRegex)
            task.versionRegexScope.set(tagger.versionRegexScope)
            task.noneRegex.set(tagger.noneRegex)
            task.patchRegex.set(tagger.patchRegex)
            task.minorRegex.set(tagger.minorRegex)
            task.majorRegex.set(tagger.majorRegex)
            task.exportToGithubEnv.set(exportToGithub != null)
            task.warningsAsErrors.set(tagger.warningsAsErrors)
            task.provenance.set(tagger.provenance)
            task.provenanceFile.set(tagger.provenanceFile)
            task.showCommands.set(tagger.showCommands)
        }
    }

    private fun registerTagTask(project: Project, tagger: TaggerExtension) = project.tasks.register("tag", TagVersion::class.java) { task ->
        task.group = "versioning"
        task.description = "Side effect: create annotated Git tag at project.version. Only run after calculateVersion confirms snapshot == false."
        task.workingDirectory.set(tagger.workingDirectory)
        task.gitDirectory.set(tagger.gitDirectory)
        task.releaseBranch.set(tagger.releaseBranchProperty)
        task.userName.set(tagger.userNameProperty)
        task.userEmail.set(tagger.userEmailProperty)
        task.warningsAsErrors.set(tagger.warningsAsErrors)
        task.pushScope.set(tagger.pushScope)
        task.failOnTagConflict.set(tagger.failOnTagConflict)
        task.configurationWarnings.set(
            task.pushScope.map(TagWarnings::forConfiguration).orElse(TagWarnings.forConfiguration(null)),
        )
        task.provenance.set(tagger.provenance)
        task.provenanceFile.set(tagger.provenanceFile)
        tagger.allowDetachedHeadProperty.orNull?.let { task.allowDetachedHead.set(it) }
        task.showCommands.set(tagger.showCommands)
        val initial = project.version.toString()
        task.version = initial
        task.versionProperty.convention(project.provider { if (task.version == initial) tagger.releaseVersion.get() else task.version })
        task.skipSnapshots(tagger, task.versionProperty)
        task.mustRunAfter(project.tasks.named("check"))
        task.mustRunAfter(project.provider { project.getTasksByName("check", true).toList() })
    }

    private fun registerCommitReportTask(project: Project, tagger: TaggerExtension) {
        project.tasks.register("commitReport", CommitReport::class.java) { task ->
            task.group = "versioning"
            task.description = "Read-only: report semver signals in recent commit messages"
            task.workingDirectory.set(tagger.workingDirectory)
            task.gitDirectory.set(tagger.gitDirectory)
            task.showCommands.set(tagger.showCommands)
        }
    }

    private fun Task.skipSnapshots(tagger: TaggerExtension, version: Provider<String>) {
        val snapshot = tagger.snapshotProject
        // Once a task has been disabled, a later project version cannot safely re-enable its finalizers.
        if (snapshot.get()) {
            snapshot.set(true)
            enabled = false
        }
        onlyIf("release version is stable") { !snapshot.get() && !version.get().contains("SNAPSHOT") }
    }

    private fun registerValidateGithubReleaseAssetsTask(
        project: Project,
        tagger: TaggerExtension,
        version: Provider<String>,
    ) = project.tasks.register("validateGithubReleaseAssets", ValidateGithubReleaseAssets::class.java) { task ->
        task.group = "verification"
        task.description = "Validates all configured GitHub release assets exist"
        task.assets.from(tagger.githubReleaseAssets)
        task.githubReleaseEnabled.set(tagger.githubReleaseEnabled)
        task.enabled = tagger.githubReleaseEnabled.get()
        task.skipSnapshots(tagger, version)
    }

    private fun registerGithubReleaseTask(
        project: Project,
        tagger: TaggerExtension,
        tag: Any,
        version: Provider<String>,
    ) = project.tasks.register("githubRelease", Exec::class.java) { task ->
        task.group = "versioning"
        task.description =
            "Side effect: create GitHub release (published by default, configurable via githubReleaseDraft) via gh CLI. Requires tag to run first. Disabled for -SNAPSHOT versions. Idempotent - skips if release exists."
        task.enabled = tagger.githubReleaseEnabled.get()
        task.skipSnapshots(tagger, version)
        task.dependsOn(tag)
        val verified = tagger.verification.isPresent
        val draft = tagger.githubReleaseDraft
        task.doFirst { require(!verified || draft.get()) { "Verified GitHub releases require draft mode" } }
        val arguments = project.objects.newInstance(GithubReleaseCreateArguments::class.java)
        arguments.version.set(version)
        arguments.draft.set(tagger.githubReleaseDraft)
        task.commandLine("sh")
        task.argumentProviders.add(arguments)
    }

    private fun registerGithubReleaseUploadTask(
        project: Project,
        tagger: TaggerExtension,
        githubRelease: Any,
        validateAssets: Any,
        version: Provider<String>,
    ) = project.tasks.register("githubReleaseUpload", GithubAssetsTask::class.java) { task ->
        task.configureVerification(tagger, version, publish = false)
        task.group = "versioning"
        task.description =
            "Side effect: upload assets to GitHub release via gh CLI. Requires githubRelease to run first. Disabled for -SNAPSHOT versions or when no assets configured. Idempotent - skips files already uploaded."
        task.enabled = tagger.githubReleaseEnabled.get()
        task.skipSnapshots(tagger, version)
        task.onlyIf("GitHub release assets are configured") { it.inputs.files.isEmpty.not() }
        if (tagger.verification.orNull?.resume != true) task.dependsOn(githubRelease)
        task.dependsOn(validateAssets)
        task.inputs.files(tagger.githubReleaseAssets)
        val arguments = project.objects.newInstance(GithubReleaseUploadArguments::class.java)
        arguments.version.set(version)
        arguments.projectDirectory.set(project.layout.projectDirectory)
        arguments.assets.from(tagger.githubReleaseAssets)
        task.commandLine("sh")
        task.argumentProviders.add(arguments)
    }

    private fun registerGithubReleasePublishTask(
        project: Project,
        tagger: TaggerExtension,
        githubReleaseUpload: Any,
        version: Provider<String>,
    ) = project.tasks.register("githubReleasePublish", GithubAssetsTask::class.java) { task ->
        task.configureVerification(tagger, version, publish = true)
        task.group = "versioning"
        task.description =
            "Side effect: publish draft GitHub release via gh CLI. Requires githubReleaseUpload to run first. Disabled for -SNAPSHOT versions or when githubReleaseDraft is false. Idempotent - skips if already published."
        task.enabled = tagger.githubReleaseEnabled.get()
        task.skipSnapshots(tagger, version)
        task.inputs.property("githubReleaseDraft", tagger.githubReleaseDraft)
        task.onlyIf("GitHub release is a draft") { it.inputs.properties["githubReleaseDraft"] == true }
        task.dependsOn(githubReleaseUpload)
        task.commandLine("sh", "-c", publishReleaseScript(), "sh")
        task.argumentProviders.add { listOf(version.get()) }
    }

    private fun publishReleaseScript() = """
        version="$1"
        if gh release view "${'$'}version" --json isDraft --jq ".isDraft" | grep -q "false"; then
            echo "Release ${'$'}version already published, skipping"
        else
            gh release edit "${'$'}version" --draft=false || {
                edit_status=$?
                if draft=$(gh release view "${'$'}version" --json isDraft --jq ".isDraft") && [ "${'$'}draft" = "false" ]; then
                    echo "GitHub confirmed release ${'$'}version was published after the edit failed"
                else
                    exit "${'$'}edit_status"
                fi
            }
        fi
    """.trimIndent()

    private fun registerReleaseTask(
        project: Project,
        tagger: TaggerExtension,
        tag: Any,
        githubRelease: Any,
        githubReleaseUpload: Any,
        githubReleasePublish: Any,
        version: Provider<String>,
    ) {
        project.tasks.register("release", ReleaseVersion::class.java) { task ->
            task.group = "versioning"
            task.description =
                "Orchestrator: assemble, then tag, optionally publish and create GitHub release. Disabled for -SNAPSHOT versions."
            configureReleaseTask(task, project, tagger, tag, githubRelease, githubReleaseUpload, githubReleasePublish, version)
        }
    }

    private fun configureReleaseTask(
        task: ReleaseVersion,
        project: Project,
        tagger: TaggerExtension,
        tag: Any,
        githubRelease: Any,
        githubReleaseUpload: Any,
        githubReleasePublish: Any,
        version: Provider<String>,
    ) {
        task.workingDirectory.set(tagger.workingDirectory)
        task.gitDirectory.set(tagger.gitDirectory)
        task.releaseBranch.set(tagger.releaseBranchProperty)
        task.showCommands.set(tagger.showCommands)
        val initial = project.version.toString()
        task.version = initial
        task.versionProperty.convention(project.provider { if (task.version == initial) version.get() else task.version })
        task.skipSnapshots(tagger, task.versionProperty)
        task.dependsOn(project.tasks.named("assemble"))
        task.mustRunAfter(project.tasks.named("check"))
        task.dependsOn(
            project.provider {
                task.versionProperty.finalizeValue()
                require(task.versionProperty.get() == version.get()) {
                    "Tag and release versions differ. Configure tagger.releaseVersion to set both."
                }
                tag
            },
        )
        task.finalizedBy(githubRelease)
        task.finalizedBy(githubReleaseUpload)
        task.finalizedBy(githubReleasePublish)
        task.finalizedBy(
            project.provider {
                task.versionProperty.finalizeValue()
                if (task.enabled && !tagger.snapshotProject.get() && !task.versionProperty.get().contains("SNAPSHOT")) {
                    project.getTasksByName("publish", true).toList()
                } else {
                    emptyList()
                }
            },
        )
    }
}
