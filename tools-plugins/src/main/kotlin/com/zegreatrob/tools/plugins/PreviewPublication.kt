package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.ArchiveEvidence
import com.zegreatrob.tools.archive.MissingArchive
import com.zegreatrob.tools.archive.internal.writePublicationPreview
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.security.MessageDigest

@DisableCachingByDefault(because = "Always checks staged evidence and prints the preview")
abstract class PreviewPublication : DefaultTask() {
    @get:Input
    abstract val comparisonVersion: Property<String>

    @get:Input
    @get:Option(option = "candidate", description = "Fresh stable release version")
    abstract val candidate: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:Internal
    abstract val toolsDirectory: DirectoryProperty

    @get:Optional
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val assets: DirectoryProperty

    @get:Optional
    @get:Input
    @get:Option(option = "absence", description = "Confirmed first-release, unpublished, missing-manifest or missing-versions")
    abstract val absence: Property<String>

    @get:Input
    @get:Option(option = "require-listing", description = "Require a successfully retrieved GitHub release listing")
    val requireListing: Property<Boolean> = project.objects.property(Boolean::class.java).convention(false)

    @get:OutputFile
    abstract val plan: RegularFileProperty

    @TaskAction
    fun preview() {
        val output = plan.get().asFile
        java.nio.file.Files.deleteIfExists(output.toPath())
        val version = comparisonVersion.get()
        val next = candidate.get()
        val directory = assets.orNull?.asFile
        val evidence = when (val reason = absence.orNull) {
            null -> stagedEvidence(version, requireNotNull(directory), requireListing.get())
            "first-release" -> ArchiveEvidence.firstRelease()
            else -> ArchiveEvidence.missing(version, MissingArchive.valueOf(reason.uppercase().replace('-', '_')))
        }
        logger.quiet(writePublicationPreview(archive, next, manifest.get().asFile, toolsDirectory.get().asFile, evidence, requireListing.get(), output))
    }
}

internal fun File.digest() = MessageDigest.getInstance("SHA-256").digest(readBytes()).toHexString()

internal val stable = Regex("""(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)""")

internal fun newer(a: String, b: String) = a.split('.').zip(b.split('.'))
    .firstOrNull { it.first != it.second }?.let { it.first.toBigInteger() > it.second.toBigInteger() } == true
