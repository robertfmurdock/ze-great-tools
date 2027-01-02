package com.zegreatrob.tools.fingerprint

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.security.MessageDigest

@CacheableTask
abstract class FingerprintTask : DefaultTask() {
    @get:ServiceReference
    internal abstract val klibWarnings: Property<KlibWarnings>

    @get:Input
    internal abstract val warningsAsErrors: Property<Boolean>

    @get:Input
    internal abstract val configurationWarnings: ListProperty<String>

    init {
        klibWarnings.set(project.klibWarnings())
        warningsAsErrors.convention(false)
        configurationWarnings.convention(emptyList())
        replayVersions.convention(emptyList())
    }

    /** Non-secret strings printed in the manifest in key order. A later put replaces the same key. */
    @get:Input
    abstract val namedValues: MapProperty<String, String>

    @get:Nested
    internal val namedClasspaths = mutableMapOf<String, NamedClasspath>()

    /**
     * Registers unordered regular files by basename and raw content. Each nonblank collection name
     * must be unique. Empty collections count, as do distinct files with the same basename.
     * Collection order is immaterial. Values and collections have separate namespaces.
     *
     *     namedClasspath("desktop", files("shared.jar"))
     *     namedClasspath("server", files("shared.jar", "private.jar"))
     *     namedValues.put("compiler", providers.gradleProperty("compiler"))
     */
    fun namedClasspath(name: String, files: FileCollection) {
        require(name.isNotBlank() && name !in namedClasspaths) { "Expected a unique nonblank classpath name: $name" }
        namedClasspaths[name] = NamedClasspath(name, files)
    }

    @get:Input
    abstract val pluginVersion: Property<String>

    @get:Input
    internal abstract val replayVersions: ListProperty<String>

    @get:Optional
    @get:OutputFile
    internal abstract val replayFile: RegularFileProperty

    @get:Input
    abstract val buildName: Property<String>

    @get:Input
    internal abstract val ownership: ListProperty<String>

    @get:OutputFile
    abstract val projectManifest: RegularFileProperty

    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    // Gradle snapshots each tree relative to its own root, while the digest uses baseDir.
    @get:Input
    internal val baseRelativeSourcePaths: List<String>
        get() = sourceEntries().map { it.first }

    @get:Classpath
    abstract val publishedArtifacts: ConfigurableFileCollection

    // Classpath normalization omits archive names, which the digest reads.
    // Preserve collection order so each name stays paired with its normalized content.
    @get:Input
    val classpathEntryNames: List<String>
        get() = classpath.files.map { it.name }

    @get:Input
    val publishedArtifactNames: List<String>
        get() = publishedArtifacts.files.map { it.name }

    @get:Internal
    abstract val baseDir: DirectoryProperty

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @get:OutputFile
    abstract val manifestFile: RegularFileProperty

    @get:Optional
    @get:OutputFile
    abstract val digestInputDumpFile: RegularFileProperty

    @TaskAction
    fun execute() {
        val digest = MessageDigest.getInstance("SHA-256")
        val manifest = StringBuilder()
        val context = FingerprintWarnings.reporting(warningsAsErrors.get(), logger) { warnings ->
            configurationWarnings.get().forEach(warnings::report)
            DigestContext(digestInputDumpFile.orNull?.asFile, ProjectEvidence(buildName.get(), ownership.get()), warnings, replayVersions.get())
                .also { processAllInputs(digest, it, manifest) }
        }
        writeOutputFiles(digest, manifest, context)
        projectManifest.get().asFile.writeToFile(context.projects.render())
    }

    private fun processAllInputs(digest: MessageDigest, context: DigestContext, manifest: StringBuilder) {
        namedRows().forEach { row ->
            manifest.append(row)
            context.updateBytes(digest, "named input", row.toByteArray())
        }
        processPluginVersion(digest, context, manifest)
        processClasspath(digest, context, manifest)
        processPublishedArtifacts(digest, context, manifest)
        processSources(digest, context, manifest)
    }

    private fun namedRows() = namedClasspaths.toSortedMap().values.flatMap { it.rows() } +
        namedValues.get().toSortedMap().map { (key, value) -> "value|${key.escaped()}|${value.escaped()}\n" }

    private fun processPluginVersion(digest: MessageDigest, context: DigestContext, manifest: StringBuilder) {
        manifest.append("pluginVersion|").append(pluginVersion.get()).append("|\n")
        context.updateBytes(digest, "pluginVersion(prefix)", "pluginVersion=".toByteArray())
        context.updateVersion(digest, pluginVersion.get())
    }

    private fun processClasspath(digest: MessageDigest, context: DigestContext, manifest: StringBuilder) {
        classpath.files.sortedBy { it.name }.forEach { file ->
            processFileEntry(digest, context, manifest, file, "classpath")
        }
    }

    private fun processPublishedArtifacts(digest: MessageDigest, context: DigestContext, manifest: StringBuilder) {
        publishedArtifacts.files.sortedBy { it.name }.forEach { file ->
            klibWarnings.get().inspect(file, context.warnings) { context.projects.artifactOwner(file) }
            processFileEntry(digest, context, manifest, file, "artifact")
        }
    }

    private fun processFileEntry(
        digest: MessageDigest,
        context: DigestContext,
        manifest: StringBuilder,
        file: java.io.File,
        category: String,
    ) {
        val sha256 = file.sha256Hex()
        context.projects.record(category, file, file.name, sha256)
        manifest.append("$category|").append(file.name).append("|").append(file.length()).append("|").append(sha256).append("\n")
        addFileToDigest(digest, context, category, file, sha256)
    }

    private fun addFileToDigest(digest: MessageDigest, context: DigestContext, category: String, file: java.io.File, sha256: String) {
        val fileContext = "$category[fileName=${file.name} fileLength=${file.length()}]"
        addFileMetadataToDigest(digest, context, fileContext, file.name, file.length().toString(), sha256)
    }

    private fun addFileMetadataToDigest(
        digest: MessageDigest,
        context: DigestContext,
        fileContext: String,
        name: String,
        length: String,
        sha256: String,
    ) {
        addFieldToDigest(digest, context, "$fileContext file.name", name.toByteArray())
        addFieldToDigest(digest, context, "$fileContext file.length", length.toByteArray())
        addFieldToDigest(digest, context, "$fileContext content.sha256", sha256.toByteArray())
    }

    private fun addFieldToDigest(digest: MessageDigest, context: DigestContext, label: String, value: ByteArray) {
        context.updateByte(digest, "$label sep(0)", 0)
        context.updateBytes(digest, label, value)
    }

    private fun sourceEntries(): List<Pair<String, java.io.File>> {
        val baseDirFile = baseDir.get().asFile
        return sources.files.filter { it.isFile }
            .map { it.relativeTo(baseDirFile).invariantSeparatorsPath to it }
            .sortedBy { it.first }
    }

    private fun processSources(digest: MessageDigest, context: DigestContext, manifest: StringBuilder) {
        sourceEntries().forEach { (path, file) ->
            processSourceFile(digest, context, manifest, file, path)
        }
    }

    private fun processSourceFile(
        digest: MessageDigest,
        context: DigestContext,
        manifest: StringBuilder,
        file: java.io.File,
        relPath: String,
    ) {
        val bytes = file.readBytes()
        val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes).toHex()
        context.projects.record("source", file, relPath, sha256)
        manifest.append("source|$relPath|${file.length()}|$sha256\n")
        addSourceBytesToDigest(digest, context, relPath, bytes)
    }

    private fun addSourceBytesToDigest(digest: MessageDigest, context: DigestContext, relPath: String, bytes: ByteArray) {
        val fileContext = "sources[path=$relPath length=${bytes.size}]"
        addFieldToDigest(digest, context, "$fileContext file.path", relPath.toByteArray())
        addFieldToDigest(digest, context, "$fileContext file.bytes", bytes)
    }

    private fun writeOutputFiles(digest: MessageDigest, manifest: StringBuilder, context: DigestContext) {
        val hash = digest.digest().toHex()
        outputFile.get().asFile.writeText(hash)
        manifestFile.get().asFile.writeToFile(manifest.toString())
        replayFile.orNull?.asFile?.writeToFile(context.replay(buildName.get(), pluginVersion.get(), hash))
        context.writeDump()
    }
}

internal class NamedClasspath(
    @get:Input val name: String,
    @get:InputFiles @get:PathSensitive(PathSensitivity.NAME_ONLY) val files: FileCollection,
) {
    // Gradle omits missing roots from InputFiles snapshots. Adding one must still invalidate a successful run.
    @get:Input
    val declaredNames: List<String>
        get() = files.files.map { it.name }.sorted()

    fun rows(): List<String> {
        val group = name.escaped()
        val entries = files.files.map { file ->
            require(file.isFile) { "Expected a regular file in $name: $file" }
            "entry|$group|${file.name.escaped()}|${file.length()}|${file.sha256Hex()}\n"
        }
        return listOf("collection|$group\n") + entries.sorted()
    }
}

private fun String.escaped() = replace("%", "%25").replace("|", "%7C").replace("\r", "%0D").replace("\n", "%0A")

private fun java.io.File.sha256Hex(): String {
    val md = MessageDigest.getInstance("SHA-256")
    if (isFile) {
        return md.digest(readBytes()).toHex()
    }
    if (isDirectory) {
        processDirectoryContents(md)
    }
    return md.digest().toHex()
}

private fun java.io.File.processDirectoryContents(md: MessageDigest) {
    walkTopDown().filter { it.isFile }.sortedBy { it.relativeTo(this).invariantSeparatorsPath }.forEach { file ->
        updateDirectoryHash(md, file)
    }
}

private fun java.io.File.updateDirectoryHash(md: MessageDigest, file: java.io.File) {
    val rel = file.relativeTo(this).invariantSeparatorsPath
    md.update(rel.toByteArray(Charsets.UTF_8))
    md.update(0)
    md.update(file.readBytes())
    md.update(0)
}

private class DigestContext(
    private val dumpFile: java.io.File?,
    val projects: ProjectEvidence,
    val warnings: FingerprintWarnings,
    versions: List<String>,
) {
    private val replays = versions.associateWith { MessageDigest.getInstance("SHA-256") }

    fun replay(build: String, version: String, hash: String) = buildString {
        appendLine(row("replay-v1", build, version, hash))
        replays.forEach { (alias, digest) -> appendLine(row(alias, digest.digest().toHex())) }
    }

    fun updateVersion(digest: MessageDigest, version: String) {
        record(digest, "pluginVersion(value)", version.toByteArray())
        replays.forEach { (alias, replay) -> replay.update(alias.toByteArray()) }
    }

    private val dump = if (dumpFile != null) StringBuilder() else null
    private var step = 0

    fun updateBytes(digest: MessageDigest, context: String, bytes: ByteArray) {
        record(digest, context, bytes)
        replays.values.forEach { it.update(bytes) }
    }

    private fun record(digest: MessageDigest, context: String, bytes: ByteArray) {
        if (dump != null) writeLine(context, "len=${bytes.size} hex=${bytes.toHex()} ascii=${bytes.toString(Charsets.UTF_8)}")
        digest.update(bytes)
    }

    fun updateByte(digest: MessageDigest, context: String, value: Int) {
        if (dump != null) writeLine(context, "len=1 hex=${"%02x".format(value and 0xFF)} ascii=\\u${"%04x".format(value and 0xFF)}")
        digest.update(value.toByte())
        replays.values.forEach { it.update(value.toByte()) }
    }

    fun writeDump() {
        if (dump != null && dumpFile != null) {
            dumpFile.writeToFile(dump.toString())
        }
    }

    private fun writeLine(context: String, detail: String) {
        dump?.append("%04d".format(step++))?.append(" | ")?.append(context)?.append(" | ")?.append(detail)?.append('\n')
    }
}
