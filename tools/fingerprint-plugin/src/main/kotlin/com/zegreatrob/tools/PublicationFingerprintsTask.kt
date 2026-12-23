package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.ConventionUse
import com.zegreatrob.tools.fingerprint.FingerprintExtension
import com.zegreatrob.tools.fingerprint.FingerprintWarnings
import com.zegreatrob.tools.fingerprint.KlibWarnings
import com.zegreatrob.tools.fingerprint.OMITTED_PUBLICATION_PROJECTS
import com.zegreatrob.tools.fingerprint.klibWarnings
import com.zegreatrob.tools.fingerprint.row
import com.zegreatrob.tools.fingerprint.toHex
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.FileCollection
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.publish.maven.tasks.GenerateMavenPom
import org.gradle.api.publish.tasks.GenerateModuleMetadata
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
import java.io.File
import java.io.OutputStream
import java.security.DigestOutputStream
import java.security.MessageDigest

/** Selects the default publication manifest and its producer from one included build. */
fun Project.includedPublicationManifest(buildName: String): FileCollection {
    val build = gradle.includedBuild(buildName)
    return files(build.projectDir.resolve("build/publication-fingerprints.tsv"))
        .builtBy(build.task(":generatePublicationFingerprints"))
}

internal fun Project.registerPublicationFingerprints(
    extension: FingerprintExtension,
    publicationProjectsUse: ConventionUse,
): TaskProvider<PublicationFingerprintsTask> {
    val local = publicationIndex()
    return tasks.register("generatePublicationFingerprints", PublicationFingerprintsTask::class.java) { task ->
        task.group = "verification"
        task.description = "Records Maven publication files and their SHA-256 digests"
        task.buildVersion.set(provider { version.toString() })
        task.targetSelection.convention("default")
        task.indexes.from(local.flatMap { it.output })
        task.indexes.from(
            extension.publicationProjects.map { selected ->
                resolveInputs(selectedPaths(selected), "publication-fingerprints")
            },
        )
        task.includedManifests.from(
            extension.includedBuilds.map { names ->
                names.map(::includedPublicationManifest)
            },
        )
        task.manifest.set(layout.buildDirectory.file("publication-fingerprints.tsv"))
        task.configurationWarnings.set(
            provider {
                val omitted = publicationProjectsUse.usedWhile { extension.publicationProjects.get() }
                listOfNotNull(OMITTED_PUBLICATION_PROJECTS.takeIf { omitted && extension.includedProjects.get().isNotEmpty() })
            },
        )
    }
}

internal fun Project.exposePublicationIndex() {
    val index = publicationIndex()
    configurations.consumable("publicationFingerprintsElements") { variant ->
        variant.fingerprintVariant(this, "publication-fingerprints")
        variant.outgoing.artifact(index.flatMap { it.output })
    }
}

private fun Project.publicationIndex() = tasks.register("indexPublicationFiles", IndexPublicationFiles::class.java) { task ->
    task.group = "verification"
    task.description = "Fingerprints this project's Maven publications"
    task.output.set(layout.buildDirectory.file("fingerprint/publications.tsv"))
    task.publications.set(provider { publicationInputs() })
}

private fun Project.publicationInputs(): List<PublicationFiles> {
    val build = rootProject.buildTreePath.takeUnless { it == ":" } ?: rootProject.name
    return selectedPublications().map { publicationFiles(build, it) }
}

internal fun Project.selectedPublications(): Collection<MavenPublication> {
    val names = extensions.findByType(FingerprintExtension::class.java)?.publicationNames?.orNull.orEmpty()
    val publications = extensions.findByType(PublishingExtension::class.java)?.publications?.withType(MavenPublication::class.java)
    if (names.isEmpty()) return publications.orEmpty()
    return names.map { name ->
        requireNotNull(publications?.findByName(name)) { "Unknown Maven publication '$name' in project $path" }
    }
}

private fun Project.publicationFiles(build: String, publication: MavenPublication): PublicationFiles {
    val owner = row(build, path, publication.name, publication.groupId, publication.artifactId, publication.version)
    val suffix = publication.name.replaceFirstChar { it.uppercaseChar() } + "Publication"
    val pom = tasks.named("generatePomFileFor$suffix", GenerateMavenPom::class.java).flatMap { it.destinationFile }
    val metadata = tasks.named("generateMetadataFileFor$suffix", GenerateModuleMetadata::class.java).flatMap { it.outputFile }
    val artifacts = publication.artifacts.map { artifact ->
        val role = row(artifact.extension, artifact.classifier.orEmpty())
        PublicationArtifact(role, files(artifact.file).builtBy(artifact.buildDependencies))
    }
    val roles = artifacts.map { it.role } + listOf(pomRole, moduleRole)
    require(roles.distinct().size == roles.size) { "Duplicate publication file role for $owner: $roles" }
    return PublicationFiles(owner, "$build $path", pom, metadata, artifacts)
}

private val pomRole = row("pom", "")
private val moduleRole = row("module", "")

internal class PublicationArtifact(
    @get:Input val role: String,
    @get:InputFiles @get:PathSensitive(PathSensitivity.NONE) val file: FileCollection,
)

internal class PublicationFiles(
    @get:Input val owner: String,
    @get:Internal val warningOwner: String,
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) val pom: Provider<RegularFile>,
    @get:InputFiles @get:PathSensitive(PathSensitivity.NONE) val metadata: Provider<RegularFile>,
    @get:Nested val artifacts: List<PublicationArtifact>,
) {
    fun rows(klibWarnings: KlibWarnings, warnings: FingerprintWarnings) = buildList {
        val descriptor = pom.get().asFile
        add(fingerprint(pomRole, descriptor))
        // Gradle registers a metadata task even for componentless publications, then skips it.
        if (descriptor.readText().contains("do_not_remove: published-with-gradle-metadata")) {
            add(fingerprint(moduleRole, metadata.get().asFile))
        }
        artifacts.forEach {
            val file = it.file.singleFile
            klibWarnings.inspect(file, warnings) { warningOwner }
            add(fingerprint(it.role, file))
        }
    }

    private fun fingerprint(role: String, file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val size = file.inputStream().use { it.copyTo(DigestOutputStream(OutputStream.nullOutputStream(), digest)) }
        return "$owner\t$role\t$size\t${digest.digest().toHex()}"
    }
}

@CacheableTask
internal abstract class IndexPublicationFiles : DefaultTask() {
    @get:ServiceReference
    internal abstract val klibWarnings: Property<KlibWarnings>

    @get:Input
    internal abstract val warningsAsErrors: Property<Boolean>

    @get:Internal
    internal abstract val configurationWarnings: ListProperty<String>

    init {
        klibWarnings.set(project.klibWarnings())
        warningsAsErrors.convention(false)
        configurationWarnings.convention(emptyList())
    }

    @get:Nested
    abstract val publications: ListProperty<PublicationFiles>

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun write() {
        val warnings = FingerprintWarnings(warningsAsErrors.get(), logger::warn)
        configurationWarnings.get().forEach(warnings::report)
        val rows = publications.get().flatMap { it.rows(klibWarnings.get(), warnings) }
        warnings.failIfEscalated()
        output.get().asFile.writeText(rows.sorted().joinToString("\n"))
    }
}

@CacheableTask
abstract class PublicationFingerprintsTask : DefaultTask() {
    @get:Input
    abstract val buildVersion: Property<String>

    @get:Input
    abstract val targetSelection: Property<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val indexes: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val includedManifests: ConfigurableFileCollection

    @get:OutputFile
    abstract val manifest: RegularFileProperty

    @get:Input
    internal abstract val warningsAsErrors: Property<Boolean>

    @get:Internal
    internal abstract val configurationWarnings: ListProperty<String>

    init {
        warningsAsErrors.convention(false)
        configurationWarnings.convention(emptyList())
    }

    @TaskAction
    fun writeManifest() {
        val warnings = FingerprintWarnings(warningsAsErrors.get(), logger::warn)
        configurationWarnings.get().forEach(warnings::report)
        warnings.failIfEscalated()
        val header = row("publication-fingerprints-v1", buildVersion.get(), targetSelection.get(), "complete")
        val included = includedManifests.flatMap { file ->
            val lines = file.readLines()
            require(lines.firstOrNull() == header) { "Incompatible publication manifest in $file. Expected $header" }
            lines.drop(1)
        }
        val rows = (indexes.flatMap { it.readLines() } + included).sorted()
        manifest.get().asFile.writeText((listOf(header) + rows).joinToString("\n", postfix = "\n"))
    }
}
