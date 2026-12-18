@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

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

    private fun commit(message: String) = CommitRef(
        id = message,
        authorEmail = "author@example.test",
        committerEmail = "committer@example.test",
        dateTime = Instant.fromEpochSeconds(0),
        parents = emptyList(),
        fullMessage = message,
    )
}
