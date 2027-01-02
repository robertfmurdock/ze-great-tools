package com.zegreatrob.tools.npm

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.nio.file.Files

@DisableCachingByDefault(because = "Requires current npm acceptance evidence")
abstract class DeliverNpmPackage : DefaultTask() {
    @get:Option(option = "approved-sha256", description = "SHA-256 recorded by the tarball verification step")
    @get:Input
    abstract val approvedSha256: Property<String>

    @get:Option(option = "operation", description = "Verify only (default), publish changes or authorize first publication")
    @get:Input
    abstract val operation: Property<NpmOperation>

    @get:OutputFile abstract val deliveredVersion: RegularFileProperty

    @get:Input internal abstract val packageName: Property<String>

    @get:Input internal abstract val registry: Property<String>

    @get:Input internal abstract val releaseVersion: Property<String>

    @get:Input internal abstract val excludedFields: SetProperty<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    internal abstract val candidate: RegularFileProperty

    @TaskAction
    fun deliver() {
        val report = deliveredVersion.get().asFile
        Files.deleteIfExists(report.toPath())
        val approved = ApprovedNpmPackage(packageName.get(), releaseVersion.get(), candidate.get().asFile, approvedSha256.get())
        require(registry.get() == PUBLIC_NPM) { "Delivery requires the public npm registry" }
        val actual = NpmRegistry(PUBLIC_NPM).deliver(approved, operation.get(), excludedFields.get(), ::publishPublic)
        report.writeText("$actual\n")
        logger.lifecycle("Verified npm delivery: ${packageName.get()}@$actual")
    }
}
