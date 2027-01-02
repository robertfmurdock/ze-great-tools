package com.zegreatrob.tools.tagger

import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject

internal data class ReleaseVerification(val expectedSha: String, val attempt: File, val resume: Boolean) : java.io.Serializable

@DisableCachingByDefault(because = "Reads and updates a remote release")
abstract class GithubAssetsTask : Exec() {
    @get:Inject
    protected abstract val processes: ExecOperations

    @get:Input
    @get:Optional
    internal abstract val verification: Property<ReleaseVerification>

    @get:Input
    @get:Optional
    internal abstract val notes: Property<String>

    @get:Input
    internal abstract val requireDigests: Property<Boolean>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val verifiedAssets: ConfigurableFileCollection

    @get:Input
    abstract val releaseTag: Property<String>

    @get:Input
    abstract val publishDraft: Property<Boolean>

    internal fun configureVerification(tagger: TaggerExtension, tag: Provider<String>, publish: Boolean) {
        verification.set(tagger.verification)
        notes.set(tagger.verifiedGithubReleaseNotes)
        requireDigests.set(tagger.requireGithubAssetDigests)
        releaseTag.set(tag)
        publishDraft.set(publish)
        if (verification.isPresent) {
            verifiedAssets.from(tagger.githubReleaseAssets)
            inputs.property("verifiedDraft", tagger.githubReleaseDraft)
        }
    }

    @get:Internal
    internal abstract val promotion: Property<Long>

    /** Set only after this execution successfully promotes and verifies a draft. Absent on replay or a lost reply. */
    @get:Internal
    val promotedReleaseId: Provider<Long> get() = promotion

    override fun exec() {
        val settings = verification.orNull ?: run {
            require(!notes.isPresent && !requireDigests.get()) { "Release notes and digest checks require verifyGithubRelease" }
            return super.exec()
        }
        require(inputs.properties["verifiedDraft"] == true) { "Verified GitHub releases require draft mode" }
        val release = VerifiedGithubRelease(releaseTag.get(), settings, verifiedAssets.files, notes.orNull, requireDigests.get(), ::gh)
        if (publishDraft.get()) promotion.set(release.publish()) else release.upload()
    }

    private fun gh(arguments: List<String>): ByteArray {
        val output = ByteArrayOutputStream()
        processes.exec {
            it.workingDir(workingDir)
            it.environment = environment
            it.commandLine(listOf("sh", "-c", "exec gh \"\$@\"", "sh") + arguments)
            it.standardOutput = output
        }
        return output.toByteArray()
    }
}
