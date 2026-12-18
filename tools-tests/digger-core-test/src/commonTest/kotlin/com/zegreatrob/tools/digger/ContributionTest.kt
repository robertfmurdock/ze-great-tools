@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.core.contribution
import kotlin.test.Test
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class ContributionTest {
    @Test
    fun storyIdsAreListedInOrderOfFirstAppearanceFromOldestCommit() = setup(object {
        val newestFirstCommits = listOf(
            commit(id = "second", message = "[TOOL-9] [TOOL-2] follow up"),
            commit(id = "first", message = "[TOOL-10] [TOOL-9] start"),
        )
    }) exercise {
        MessageDigger().contribution(newestFirstCommits)
    } verify { result ->
        result.storyIds.assertIsEqualTo(listOf("TOOL-10", "TOOL-9", "TOOL-2"))
    }

    @Test
    @Suppress("DEPRECATION")
    fun deprecatedStoryIdJoinsTheStoryIds() = setup(object {
        val commits = listOf(commit(id = "only", message = "[TOOL-10] [TOOL-9] start"))
    }) exercise {
        MessageDigger().contribution(commits)
    } verify { result ->
        result.storyId.assertIsEqualTo("TOOL-10, TOOL-9")
    }

    private fun commit(id: String, message: String) = CommitRef(
        id = id,
        authorEmail = "author@example.com",
        committerEmail = "author@example.com",
        dateTime = Instant.fromEpochSeconds(0),
        parents = emptyList(),
        fullMessage = message,
    )
}
