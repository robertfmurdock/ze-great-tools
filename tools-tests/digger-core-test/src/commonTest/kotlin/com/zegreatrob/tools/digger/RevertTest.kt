package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.core.contribution
import kotlin.test.Test
import kotlin.time.Instant

class RevertTest {
    private val original = commit("a", "[major] remove API")
    private val undo = commit("b", "[none] restore API\n\nUndo: ${original.id}", original)
    private val digger = MessageDigger(revertRegex = Regex("^Undo: (?<commitId>.+)$"))

    @Test
    fun customPatchPatternCanMatchTheRevertPrefixOutsideTheCopiedSubject() = setup(object {
        val custom = MessageDigger(patchRegex = Regex("^Revert "), revertRegex = Regex("^Undo: (?<commitId>.+)$"))
        val revert = undo.copy(fullMessage = "Revert \"[major] remove API\"\n\nUndo: ${original.id}")
    }) exercise {
        custom.contribution(listOf(revert, original))
    } verify { credit ->
        credit.semver.assertIsEqualTo("Patch")
    }

    @Test
    fun anUnmarkedRevertLeavesNoExplicitSignal() = setup(object {
        val revert = undo.copy(fullMessage = "Revert \"[major] remove API\"\n\nUndo: ${original.id}")
    }) exercise {
        digger.contribution(listOf(revert, original))
    } verify { credit ->
        credit.semver.assertIsEqualTo(null)
    }

    @Test
    fun keepsIntentionalMarkersOutsideTheQuotedOriginalAndUnrelatedMajorChanges() = setup(object {
        val revert = undo.copy(fullMessage = "Revert \"[major] remove API\" [patch] fix \"login\"\n\nUndo: ${original.id}")
        val other = commit("c", "[major] replace schema", revert)
    }) exercise {
        listOf(
            digger.contribution(listOf(revert, original)).semver,
            digger.contribution(listOf(other, revert, original)).semver,
            digger.contribution(listOf(undo, original)).semver,
            MessageDigger().contribution(listOf(undo, original)).semver,
        )
    } verify { signals ->
        signals.assertIsEqualTo(listOf("Patch", "Major", "None", "Major"))
    }

    @Test
    fun rejectsInvalidInstructionsWithTheOffendingCommitAndReason() = setup(object {
        val cases = listOf(
            listOf(undo.copy(fullMessage = "Undo: abc123"), original) to "full commit ID",
            listOf(undo.copy(fullMessage = "${undo.fullMessage}\nUndo: ${original.id}"), original) to "multiple",
            listOf(commit("c", "Undo: ${original.id}", undo), undo, original) to "already",
            listOf(commit("c", "Undo: ${undo.id}", undo), undo, original) to "cancellation",
            listOf(commit("c", "Undo: ${original.id}"), original) to "ancestor",
        )
    }) exercise {
        cases.map { (commits, _) -> runCatching { digger.contribution(commits) }.exceptionOrNull() }
    } verify { failures ->
        cases.zip(failures).forEach { (case, failure) ->
            val (commits, reason) = case
            val message = failure?.message.orEmpty()
            message.contains(commits.first().id).assertIsEqualTo(true, message)
            message.contains(reason).assertIsEqualTo(true, message)
        }
    }

    private fun commit(hex: String, message: String, vararg parents: CommitRef) = CommitRef(hex.repeat(40), "a@example.org", "b@example.org", Instant.fromEpochSeconds(0), parents.map { it.id }, message)
}
