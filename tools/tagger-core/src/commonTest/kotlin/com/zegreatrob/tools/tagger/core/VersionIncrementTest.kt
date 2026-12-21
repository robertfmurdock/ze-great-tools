package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.adapter.git.CommitRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class VersionIncrementTest {
    private val versionRegex = VersionRegex(
        none = VersionRegex.Defaults.none,
        patch = VersionRegex.Defaults.patch,
        minor = VersionRegex.Defaults.minor,
        major = VersionRegex.Defaults.major,
        unified = null,
    )

    private val withReverts = versionRegex.copy(revertRegex = Regex("^Undo: (?<commitId>.+)$"))

    @Test
    fun versionMarkersInTheCommitBodyAreIgnored() {
        val commits = listOf(commit("[patch] document versioning\n\nChanging stdout format is [major]."))

        val increment = findAppropriateIncrement(commits, implicitPatch = false, versionRegex)

        assertEquals(ChangeType.Patch, increment)
    }

    @Test
    fun minorWinsOverPatchAcrossCommits() {
        val commits = listOf(commit("[patch] first"), commit("[minor] feature"), commit("[patch] last"))

        val increment = findAppropriateIncrement(commits, implicitPatch = true, versionRegex)

        assertEquals(ChangeType.Minor, increment)
    }

    @Test
    fun majorWinsOverMinorAndPatchAcrossCommits() {
        val commits = listOf(commit("[patch] first"), commit("[major] breaking change"), commit("[minor] last"))

        val increment = findAppropriateIncrement(commits, implicitPatch = true, versionRegex)

        assertEquals(ChangeType.Major, increment)
    }

    @Test
    fun unlabeledCommitContributesImplicitPatchAlongsideNone() {
        val commits = listOf(commit("[none] document feature"), commit("fix login"))

        val increment = findAppropriateIncrement(commits, implicitPatch = true, versionRegex)

        assertEquals(ChangeType.Patch, increment)
    }

    @Test
    fun unmarkedRevertUsesTheConfiguredFallback() {
        val commits = revertedMajor("Revert \"[major] remove API\"")

        val enabled = findAppropriateIncrement(commits, implicitPatch = true, withReverts)
        val disabled = findAppropriateIncrement(commits, implicitPatch = false, withReverts)

        assertEquals(ChangeType.Patch, enabled)
        assertEquals(ChangeType.None, disabled)
    }

    @Test
    fun neitherACancelledMajorNorItsExplicitNoneRevertTriggersImplicitPatch() {
        val commits = revertedMajor("[none] Revert \"[major] remove API\"")

        val enabled = findAppropriateIncrement(commits, implicitPatch = true, withReverts)
        val disabled = findAppropriateIncrement(commits, implicitPatch = false, withReverts)

        assertEquals(ChangeType.None, enabled)
        assertEquals(ChangeType.None, disabled)
    }

    private fun revertedMajor(subject: String): List<CommitRef> {
        val original = commit("[major] remove API").copy(id = "a".repeat(40))
        val revert = commit("$subject\n\nUndo: ${original.id}").copy(id = "b".repeat(40), parents = listOf(original.id))
        return listOf(revert, original)
    }

    private fun commit(message: String) = CommitRef(
        id = message,
        authorEmail = "author@example.test",
        committerEmail = "committer@example.test",
        dateTime = Instant.fromEpochSeconds(0),
        parents = emptyList(),
        fullMessage = message,
    )
}
