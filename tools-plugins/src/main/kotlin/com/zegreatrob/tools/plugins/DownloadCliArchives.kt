package com.zegreatrob.tools.plugins

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class DownloadCliArchives : DefaultTask() {
    @get:Input abstract val version: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val nativeChecksum: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val jvmChecksum: RegularFileProperty

    @get:OutputFile abstract val nativeArchive: RegularFileProperty

    @get:OutputFile abstract val jvmArchive: RegularFileProperty

    @TaskAction
    fun download() {
        val release = PublishedRelease(version.get())
        fun fetch(archive: RegularFileProperty, checksum: RegularFileProperty) {
            val target = archive.get().asFile
            val expected = checksum.get().asFile.readText().trim()
            require(releaseAsset(release.listing, release.version, target.name).digest == "sha256:$expected") { "Changed checksum for ${target.name}" }
            release.download(target.name, target)
        }
        fetch(nativeArchive, nativeChecksum)
        fetch(jvmArchive, jvmChecksum)
    }
}
