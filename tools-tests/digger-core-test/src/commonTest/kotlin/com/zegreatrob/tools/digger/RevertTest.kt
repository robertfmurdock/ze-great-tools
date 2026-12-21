package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.CommitRef
import com.zegreatrob.tools.digger.core.CommitSubjectClassifier
import com.zegreatrob.tools.digger.core.InvalidRevert
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.core.SemverType
import com.zegreatrob.tools.digger.core.WindowClassifier
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.time.Instant

class RevertTest {
    private val original = commit("a", "[major] remove API")
    private val undo = commit("b", "[none] restore API\n\nUndo: ${original.id}", original)
    private val pattern = Regex("^Undo: (?<commitId>.+)$")

    @Test
    fun cancellationReachesAnAncestorThroughTheSecondParentOfAMerge() = setup(object {
        val feature = commit("c", "[minor] add search")
        val merge = commit("d", "[none] merge", feature, original)
        val revert = undo.copy(parents = listOf(merge.id))
    }) exercise {
        window(revert, merge, feature, original).classify(original)
    } verify { signal ->
        signal.assertIsEqualTo(null)
    }

    @Test
    fun twoIndependentCancellationsLeaveTheUnrelatedMajorIntact() = setup(object {
        val feature = commit("c", "[minor] add search", original)
        val unrelated = commit("d", "[major] replace schema", feature)
        val restoreApi = undo.copy(parents = listOf(unrelated.id))
        val removeSearch = commit("e", "[none] remove search\n\nUndo: ${feature.id}", restoreApi)
    }) exercise {
        val window = window(removeSearch, restoreApi, unrelated, feature, original)
        listOf(original, feature, unrelated).associateWith { window.classify(it) }
    } verify { signals ->
        signals.getValue(original).assertIsEqualTo(null)
        signals.getValue(feature).assertIsEqualTo(null)
        signals.getValue(unrelated).assertIsEqualTo(SemverType.Major)
    }

    @Test
    fun customPatchPatternCanMatchTheRevertPrefixOutsideTheCopiedSubject() = setup(object {
        val revert = undo.copy(fullMessage = "Revert \"[major] remove API\"\n\nUndo: ${original.id}")
    }) exercise {
        window(revert, original, patch = Regex("^Revert ")).classify(revert)
    } verify { signal ->
        signal.assertIsEqualTo(SemverType.Patch)
    }

    @Test
    fun markerBetweenQuotedPhrasesStillCountsOnTheRevert() = setup(object {
        val revert = undo.copy(fullMessage = "Revert \"[major] remove API\" [patch] fix \"login\"\n\nUndo: ${original.id}")
    }) exercise {
        window(revert, original).classify(revert)
    } verify { signal ->
        signal.assertIsEqualTo(SemverType.Patch)
    }

    @Test
    fun rejectsAnAbbreviatedId() = rejects("full commit ID", undo.copy(fullMessage = "Undo: abc123"), original)

    @Test
    fun rejectsMultipleMatchesEvenForTheSameTarget() = rejects(
        "multiple",
        undo.copy(fullMessage = "${undo.fullMessage}\nUndo: ${original.id}"),
        original,
    )

    @Test
    fun rejectsASecondCancellationOfTheSameCommit() = rejects("already", commit("c", "Undo: ${original.id}", undo), undo, original)

    @Test
    fun rejectsCancellingACancellation() = rejects("cancellation", commit("c", "Undo: ${undo.id}", undo), undo, original)

    @Test
    fun rejectsANonAncestorInTheSameWindow() = rejects("ancestor", commit("c", "Undo: ${original.id}"), original)

    private fun rejects(reason: String, offending: CommitRef, vararg others: CommitRef) = setup(object {}) exercise {
        runCatching { window(offending, *others) }.exceptionOrNull()
    } verify { failure ->
        val message = assertIs<InvalidRevert>(failure).message
        message.contains(offending.id).assertIsEqualTo(true, message)
        message.contains(reason).assertIsEqualTo(true, message)
    }

    private fun window(vararg commits: CommitRef, patch: Regex = MessageDigger.Defaults.patchRegex) = WindowClassifier(
        classifier = with(MessageDigger.Defaults) { CommitSubjectClassifier(majorRegex, minorRegex, patch, noneRegex, null) },
        commits = commits.toList(),
        revertRegex = pattern,
        warn = { kotlin.test.fail(it) },
    )

    private fun commit(hex: String, message: String, vararg parents: CommitRef) = CommitRef(
        id = hex.repeat(40),
        authorEmail = "a@example.org",
        committerEmail = "b@example.org",
        dateTime = Instant.fromEpochSeconds(0),
        parents = parents.map { it.id },
        fullMessage = message,
    )
}
