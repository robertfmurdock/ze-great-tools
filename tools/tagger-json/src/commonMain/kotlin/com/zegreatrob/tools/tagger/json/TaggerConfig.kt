package com.zegreatrob.tools.tagger.json

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.conventions.CommitConventionDescriptions
import com.zegreatrob.tools.conventions.ConventionSetting
import com.zegreatrob.tools.tagger.core.VersionRegex
import kotlinx.serialization.Serializable

@Serializable
@InternalToolsApi
data class TaggerConfig(
    @ConventionSetting("Push only the new tag (requested, default) or all local tags (all).")
    val pushScope: String? = null,
    @ConventionSetting("Verify the calculated version and commit before tagging (required by default, or disabled).")
    val provenance: String? = null,
    @ConventionSetting("Calculation record path relative to the target repository or absolute.")
    val provenanceFile: String? = null,
    @ConventionSetting("Branch whose builds produce release versions; other branches produce -SNAPSHOT versions.")
    val releaseBranch: String? = null,
    @ConventionSetting("Bump the patch version when no commit since the last release matches a version pattern.")
    val implicitPatch: Boolean? = null,
    @ConventionSetting("Allow version calculation in detached HEAD state, which can produce unreliable versions.")
    val allowDetachedHead: Boolean? = null,
    @ConventionSetting("Always add the -SNAPSHOT suffix, overriding normal release conditions.")
    val forceSnapshot: Boolean? = null,
    @ConventionSetting(CommitConventionDescriptions.MAJOR)
    val majorRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.MINOR)
    val minorRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.PATCH)
    val patchRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.NONE)
    val noneRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.VERSION, requiredGroups = ["major", "minor", "patch", "none"])
    val versionRegex: String? = null,
    @ConventionSetting("Git user name for creating tags; defaults to the repository's git config.")
    val userName: String? = null,
    @ConventionSetting("Git user email for creating tags; defaults to the repository's git config.")
    val userEmail: String? = null,
    @ConventionSetting("Treat warnings as errors and exit with a nonzero status.")
    val warningsAsErrors: Boolean? = null,
    @ConventionSetting(CommitConventionDescriptions.REVERT, requiredGroups = ["commitId"])
    val revertRegex: String? = null,
    @ConventionSetting(CommitConventionDescriptions.VERSION_SCOPE)
    val versionRegexScope: String? = null,
    @ConventionSetting("Fail by default when HEAD has another tag and lacks the requested tag.")
    val failOnTagConflict: Boolean? = null,
)

val runtimeDefaultConfig = TaggerConfig(
    implicitPatch = true,
    forceSnapshot = false,
    majorRegex = VersionRegex.Defaults.major.pattern,
    minorRegex = VersionRegex.Defaults.minor.pattern,
    patchRegex = VersionRegex.Defaults.patch.pattern,
    noneRegex = VersionRegex.Defaults.none.pattern,
    warningsAsErrors = false,
)
