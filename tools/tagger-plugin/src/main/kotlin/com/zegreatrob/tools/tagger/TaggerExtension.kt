package com.zegreatrob.tools.tagger

import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.tagger.core.TagWarnings
import com.zegreatrob.tools.tagger.core.TaggerCore
import com.zegreatrob.tools.tagger.core.VersionRegex
import com.zegreatrob.tools.tagger.core.calculateNextVersion
import com.zegreatrob.tools.tagger.core.lastVersionAndTag
import com.zegreatrob.tools.tagger.json.ConventionFileException
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.tagger.json.decodeTaggerFile
import com.zegreatrob.tools.tagger.json.loadConventionConfig
import com.zegreatrob.tools.tagger.json.orElse
import org.gradle.api.GradleException
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Provider
import java.io.File

open class TaggerExtension(
    objectFactory: ObjectFactory,
) {
    /**
     * Set with releaseVersion.set(providers.gradleProperty("candidate")) to supply a version for tagging
     * and GitHub releases. Defaults to project.version. Must resolve when the release graph is built.
     * Does not change publication coordinates or override a snapshot project.
     */
    val releaseVersion = objectFactory.property(String::class.java)

    internal val snapshotProject = objectFactory.property(Boolean::class.java)

    val workingDirectory = objectFactory.directoryProperty()

    internal val gitDirectory = workingDirectory.map { directory ->
        val git = directory.file(".git").asFile
        if (git.isFile) directory.dir(git.readText().removePrefix("gitdir: ").trimEnd()) else directory.dir(".git")
    }

    val githubReleaseAssets = objectFactory.fileCollection()

    val requireGithubAssetDigests = objectFactory.property(Boolean::class.java).convention(false)
    val verifiedGithubReleaseNotes = objectFactory.property(String::class.java)
    internal val verification = objectFactory.property(ReleaseVerification::class.java).apply { finalizeValueOnRead() }

    fun verifyGithubRelease(expectedSha: String, attempt: File, resume: Boolean = false) {
        verification.set(ReleaseVerification(expectedSha, attempt, resume))
    }

    private val fileConfig = workingDirectory.map { dir -> readTaggerFileFrom(dir.asFile) ?: TaggerConfig() }
    private val conventionConfig = workingDirectory.map { dir -> readConventionConfigFrom(dir.asFile) }
    private val mergedConfig = fileConfig.zip(conventionConfig, TaggerConfig::orElse)

    internal val releaseBranchProperty = objectFactory.property(String::class.java).apply {
        convention(mergedConfig.map { it.releaseBranch })
    }
    var releaseBranch: String?
        get() = releaseBranchProperty.orNull
        set(value) {
            value?.let { releaseBranchProperty.set(it) }
        }

    internal val userNameProperty = objectFactory.property(String::class.java).apply {
        convention(mergedConfig.map { it.userName })
    }
    var userName: String?
        get() = userNameProperty.orNull
        set(value) {
            value?.let { userNameProperty.set(it) }
        }

    internal val userEmailProperty = objectFactory.property(String::class.java).apply {
        convention(mergedConfig.map { it.userEmail })
    }
    var userEmail: String?
        get() = userEmailProperty.orNull
        set(value) {
            value?.let { userEmailProperty.set(it) }
        }

    val warningsAsErrors = objectFactory.property(Boolean::class.java).apply {
        convention(mergedConfig.map { it.warningsAsErrors ?: false })
    }

    val pushScope = objectFactory.property(String::class.java).convention(mergedConfig.map { it.pushScope })
    private val conflictDefault = ConventionUse()
    private val provenanceDefault = ConventionUse()
    val failOnTagConflict = objectFactory.property(Boolean::class.java)
        .convention(mergedConfig.map { it.failOnTagConflict ?: conflictDefault.default(TaggerCore.Defaults.FAIL_ON_TAG_CONFLICT) })
    val provenance = objectFactory.property(String::class.java)
        .convention(mergedConfig.map { it.provenance ?: provenanceDefault.default(TaggerCore.Defaults.RELEASE_PROVENANCE) })
    val provenanceFile = objectFactory.property(String::class.java).convention(mergedConfig.map { it.provenanceFile })

    private val calculationInput = ProvenanceInput(provenance, provenanceDefault)
    private val tagInput = ProvenanceInput(provenance, provenanceDefault)
    internal val calculationProvenance = calculationInput.provider
    internal val tagProvenance = tagInput.provider

    internal fun calculationWarnings(task: CalculateVersion) = TagWarnings.forCalculation(calculationInput.valueForWarning(task.provenance, tagInput))

    internal fun tagWarnings(task: TagVersion) = TagWarnings.forConfiguration(
        task.pushScope.orNull,
        tagInput.valueForWarning(task.provenance, calculationInput),
        conflictDefault.valueForWarning(task.failOnTagConflict),
    )

    val implicitPatch = objectFactory.property(Boolean::class.java).apply {
        convention(mergedConfig.map { it.implicitPatch ?: true })
    }

    /**
     * When true, versioning allows detached HEAD (no upstream tracking branch).
     * When false (default), versioning fails on detached HEAD.
     * Fix the CI checkout step instead of allowing detached HEAD.
     * See: https://github.com/robertfmurdock/ze-great-tools/blob/main/docs/tagger-detached-head.md
     */
    internal val allowDetachedHeadProperty = objectFactory.property(Boolean::class.java).apply {
        convention(mergedConfig.map { it.allowDetachedHead })
    }
    var allowDetachedHead: Boolean?
        get() = allowDetachedHeadProperty.orNull
        set(value) {
            value?.let { allowDetachedHeadProperty.set(it) }
        }

    val forceSnapshot = objectFactory.property(Boolean::class.java).apply {
        convention(mergedConfig.map { it.forceSnapshot ?: false })
    }

    val githubReleaseEnabled = objectFactory.property(Boolean::class.java).convention(false)

    val githubReleaseDraft = objectFactory.property(Boolean::class.java).convention(false)

    val showCommands = objectFactory.property(Boolean::class.java).convention(false)

    val revertRegex = objectFactory.property(Regex::class.java)
        .convention(mergedConfig.map { it.revertRegex?.let(::Regex) })

    val versionRegexScope = objectFactory.property(String::class.java)
        .convention(mergedConfig.map { it.versionRegexScope })

    val versionRegex = objectFactory.property(Regex::class.java).apply {
        convention(mergedConfig.map { it.versionRegex?.let { pattern -> Regex(pattern) } })
    }

    val noneRegex = objectFactory.property(Regex::class.java).apply {
        convention(mergedConfig.map { it.noneRegex?.let { pattern -> Regex(pattern) } ?: VersionRegex.Defaults.none })
    }

    val patchRegex = objectFactory.property(Regex::class.java).apply {
        convention(mergedConfig.map { it.patchRegex?.let { pattern -> Regex(pattern) } ?: VersionRegex.Defaults.patch })
    }

    val minorRegex = objectFactory.property(Regex::class.java).apply {
        convention(mergedConfig.map { it.minorRegex?.let { pattern -> Regex(pattern) } ?: VersionRegex.Defaults.minor })
    }

    val majorRegex = objectFactory.property(Regex::class.java).apply {
        convention(mergedConfig.map { it.majorRegex?.let { pattern -> Regex(pattern) } ?: VersionRegex.Defaults.major })
    }

    @Deprecated(
        "Exposes low-level Git operations. Use lastVersionAndTag() or calculateVersion() for version queries. " +
            "May be removed in next major version.",
    )
    val core get() = createCore()

    private fun createCore() = TaggerCore(GitAdapter(workingDirectory.get().asFile.absolutePath))

    fun lastVersionAndTag() = createCore().lastVersionAndTag()

    private fun resolveAllowDetachedHead(): Boolean = allowDetachedHeadProperty.orNull ?: false

    fun calculateVersion() = createCore().calculateNextVersion(
        implicitPatch = implicitPatch.get(),
        versionRegex = versionRegex(),
        allowDetachedHead = resolveAllowDetachedHead(),
        forceSnapshot = forceSnapshot.get(),
        releaseBranch = releaseBranchProperty.orNull
            ?: throw GradleException("Please configure the tagger release branch."),
    )

    private fun versionRegex() = VersionRegex(
        none = noneRegex.get(),
        patch = patchRegex.get(),
        minor = minorRegex.get(),
        major = majorRegex.get(),
        unified = versionRegex.orNull?.also { it.validateVersionRegex() },
        revertRegex = revertRegex.orNull,
        versionRegexScope = versionRegexScope.orNull,
    )

    private fun readTaggerFileFrom(directory: File): TaggerConfig? {
        val taggerFile = File(directory, ".tagger")
        return if (taggerFile.exists()) {
            try {
                decodeTaggerFile(taggerFile.readText())
            } catch (e: Exception) {
                throw GradleException("Failed to parse .tagger file: ${e.message}", e)
            }
        } else {
            null
        }
    }

    private fun readConventionConfigFrom(directory: File): TaggerConfig = try {
        loadConventionConfig { fileName -> File(directory, fileName).takeIf(File::isFile)?.readText() }
    } catch (exception: ConventionFileException) {
        throw GradleException(exception.message ?: "", exception)
    }
}

/** Both operations share the extension. A later override or finalization cannot undo an earlier default read. */
private class ConventionUse {
    @Volatile
    var used = false
        private set

    fun <T : Any> default(value: T): T = value.also { used = true }

    @Synchronized
    fun <T : Any> valueForWarning(input: Provider<T>): T? = input.orNull.takeUnless { used }
}

private class ProvenanceInput(source: Provider<String>, private val convention: ConventionUse) {
    @Volatile
    private var inherited = false

    val provider = source.map { value ->
        if (convention.used) inherited = true
        value
    }

    // Unattributed extension reads warn too. Custom wiring can bypass these per-task providers.
    fun valueForWarning(input: Provider<String>, other: ProvenanceInput): String? = input.orNull.takeUnless { convention.used && (inherited || !other.inherited) }
}

internal fun Regex.validateVersionRegex() {
    if (
        VersionRegex.containsAllGroups(pattern)
    ) {
        return
    } else {
        throw GradleException(VersionRegex.MISSING_GROUP_ERROR)
    }
}
