package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.GitStatus
import com.zegreatrob.tools.adapter.git.TagRef
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

fun TaggerCore.calculateNextVersion(
    implicitPatch: Boolean,
    allowDetachedHead: Boolean,
    versionRegex: VersionRegex,
    forceSnapshot: Boolean,
    releaseBranch: String,
): VersionResult {
    val gitStatus = this.adapter.status()
    if (!allowDetachedHead && gitStatus.upstream.isEmpty()) {
        return VersionResult.Failure(listOf(FailureVersionReasons.NoRemote))
    }
    val (previousVersionNumber, lastTagDescription) = lastVersionAndTag()
        ?: run {
            val allTagNames = adapter.listAllTagNames()
            return if (allTagNames.isNotEmpty()) {
                VersionResult.Failure(emptyList(), lightweightTagsFound(allTagNames))
            } else {
                VersionResult.Failure(listOf(FailureVersionReasons.NoTagsExist))
            }
        }
    val previousVersionComponents = previousVersionNumber.asSemverComponents()
        ?: return VersionResult.Failure(listOf(FailureVersionReasons.VersionMissingElements))

    val incrementComponent = findAppropriateIncrement(adapter, lastTagDescription, implicitPatch, versionRegex.ignoringCase())
    val currentVersionNumber = incrementComponent?.increment(previousVersionComponents) ?: previousVersionNumber

    val reasonsToUseSnapshot = snapshotReasons(
        releaseBranch,
        currentVersionNumber,
        previousVersionNumber,
        gitStatus,
        forceSnapshot,
    )

    val shouldSnapshot = reasonsToUseSnapshot.isNotEmpty()

    val warnings = buildList {
        if (allowDetachedHead && gitStatus.upstream.isEmpty() && gitStatus.head == releaseBranch) {
            add("⚠️  Running with allowDetachedHead on release branch. Without upstream tracking, stable version may trigger unintended releases.")
        }
    }

    return VersionResult.Success(
        if (!shouldSnapshot) currentVersionNumber else "$currentVersionNumber-SNAPSHOT",
        reasonsToUseSnapshot,
        warnings,
    )
}

private fun snapshotReasons(
    releaseBranch: String,
    currentVersionNumber: String,
    previousVersionNumber: String,
    gitStatus: GitStatus,
    forceSnapshot: Boolean,
) = StatusCheck(
    gitStatus = gitStatus,
    releaseBranch = releaseBranch,
    currentVersionNumber = currentVersionNumber,
    previousVersionNumber = previousVersionNumber,
    forceSnapshot = forceSnapshot,
).let { statusCheck -> SnapshotReason.entries.filter { reason -> reason.reasonIsValid(statusCheck) } }

private fun findAppropriateIncrement(
    gitAdapter: GitAdapter,
    previousTag: String,
    implicitPatch: Boolean,
    versionRegex: VersionRegex,
): ChangeType? {
    val commits = gitAdapter.logWithRange("HEAD", "^$previousTag")
    if (commits.isEmpty()) return null

    val changeTypes = commits.map { it.changeType(versionRegex) ?: if (implicitPatch) ChangeType.Patch else null }
    val highest = changeTypes.fold(null, ::highestPriority)
    return highest ?: if (implicitPatch) ChangeType.Patch else ChangeType.None
}

private fun highestPriority(
    left: ChangeType?,
    right: ChangeType?,
) = when {
    left == null -> right
    right == null -> left
    left.priority > right.priority -> left
    else -> right
}

private fun CommitRef.changeType(versionRegex: VersionRegex) = versionRegex.changeType(subject())

private fun CommitRef.subject(): String = fullMessage.lineSequence().firstOrNull()?.trim() ?: ""

enum class ChangeType(val priority: Int) {
    Major(3) {
        override fun increment(components: List<Int>): String {
            val (major) = components
            return "${major + 1}.0.0"
        }
    },
    Minor(2) {
        override fun increment(components: List<Int>): String {
            val (major, minor) = components
            return "$major.${minor + 1}.0"
        }
    },
    Patch(1) {
        override fun increment(components: List<Int>): String {
            val (major, minor, patch) = components
            return "$major.$minor.${patch + 1}"
        }
    },
    None(0) {
        override fun increment(components: List<Int>): String {
            val (major, minor, patch) = components
            return "$major.$minor.$patch"
        }
    }, ;

    abstract fun increment(components: List<Int>): String
}

data class StatusCheck(
    val gitStatus: GitStatus,
    val releaseBranch: String,
    val currentVersionNumber: String,
    val previousVersionNumber: String,
    val forceSnapshot: Boolean,
)

enum class SnapshotReason(val message: String) {
    FORCED(Messages.FORCED) {
        override fun StatusCheck.exists() = forceSnapshot
    },
    DIRTY(Messages.DIRTY) {
        override fun StatusCheck.exists() = !gitStatus.isClean
    },
    AHEAD(Messages.AHEAD) {
        override fun StatusCheck.exists() = gitStatus.ahead != 0
    },
    BEHIND(Messages.BEHIND) {
        override fun StatusCheck.exists() = gitStatus.behind != 0
    },
    NOT_RELEASE_BRANCH(Messages.NOT_RELEASE_BRANCH) {
        override fun StatusCheck.exists() = gitStatus.head != releaseBranch
    },
    NO_NEW_VERSION(Messages.NO_NEW_VERSION) {
        override fun StatusCheck.exists() = currentVersionNumber == previousVersionNumber
    }, ;

    abstract fun StatusCheck.exists(): Boolean
    fun reasonIsValid(check: StatusCheck): Boolean = check.exists()

    private object Messages {
        const val FORCED = "Snapshot forced via --force-snapshot flag."
        const val DIRTY = "Uncommitted changes in working directory. Commit or stash before tagging."
        const val AHEAD = "Local branch ahead of remote. Push changes before tagging."
        const val BEHIND = "Local branch behind remote. Pull changes before tagging."
        const val NOT_RELEASE_BRANCH = "Not on configured release branch. Switch to release branch before tagging."
        const val NO_NEW_VERSION = "No new commits since last tag. Version unchanged."
    }
}

fun TaggerCore.tagReport() = adapter.listTags().groupBy { tag ->
    "${tag.dateTime.toLocalDateTime(TimeZone.currentSystemDefault()).year} Week ${tag.weekNumber()}"
}.toList().sortedBy { (key) -> key }.joinToString("\n") { (key, value) ->
    "$key has ${value.size} tags [${value.joinToString { tag -> tag.name }}]"
}

private fun TagRef.weekNumber() = (dateTime.toLocalDateTime(TimeZone.currentSystemDefault()).dayOfYear / 7)
    .toString()
    .padWeekNumber()

private fun String.padWeekNumber() = if (length == 1) "0$this" else this

internal fun VersionRegex.changeType(message: String): ChangeType? = when {
    unified?.containsMatchIn(message) == true -> findMatchType(message, unified)
    major.containsMatchIn(message) -> ChangeType.Major
    minor.containsMatchIn(message) -> ChangeType.Minor
    patch.containsMatchIn(message) -> ChangeType.Patch
    none.containsMatchIn(message) -> ChangeType.None
    else -> null
}

private fun findMatchType(
    message: String,
    regex: Regex,
): ChangeType? = regex.findAll(message)
    .flatMap { match -> namedChangeTypes.filter { (name, _) -> match.groups.groupExists(name) }.map { it.second } }
    .maxByOrNull(ChangeType::priority)

private val namedChangeTypes = listOf(
    "major" to ChangeType.Major,
    "minor" to ChangeType.Minor,
    "patch" to ChangeType.Patch,
    "none" to ChangeType.None,
)

private fun MatchGroupCollection?.groupExists(groupName: String): Boolean = runCatching { this?.get(groupName) != null }.getOrDefault(false)
