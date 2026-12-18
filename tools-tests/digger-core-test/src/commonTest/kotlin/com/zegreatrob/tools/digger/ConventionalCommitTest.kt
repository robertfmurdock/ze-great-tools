@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.core.CommitSubjectClassifier
import com.zegreatrob.tools.digger.core.SemverType
import com.zegreatrob.tools.test.git.CONVENTIONAL_VERSION_PATTERN
import kotlin.test.Test

class ConventionalCommitTest {
    private val classifier = CommitSubjectClassifier(
        major = Regex("BIG"),
        minor = Regex("MID"),
        patch = Regex("FIX"),
        none = Regex("NONE"),
        unified = Regex(CONVENTIONAL_VERSION_PATTERN),
        versionRegexScope = "fullMessage",
    )

    @Test
    fun classifiesHeaders() = setup(object {
        val examples = listOf(
            "feat: add search" to SemverType.Minor,
            "FEAT(api): add an endpoint" to SemverType.Minor,
            "fix: correct rounding" to SemverType.Patch,
            "fix(ui): render empty results" to SemverType.Patch,
            "feat!: remove legacy endpoint" to SemverType.Major,
            "fix(api)!: reject invalid inputs" to SemverType.Major,
            "refactor!: replace public protocol" to SemverType.Major,
            "docs: clarify behavior!" to SemverType.None,
            "chore: update fixtures" to SemverType.None,
            "fix: mention feat!: in an example" to SemverType.Patch,
            "feat(api\n\nThis is body prose): example" to null,
        )
    }) exercise {
        examples.map { (message, _) -> message to classifier.classify(message) }
    } verify { result ->
        result.assertIsEqualTo(examples)
    }

    @Test
    fun recognizesBreakingFooters() = setup(object {
        val messages = listOf(
            "fix(api): remove endpoint\n\nBREAKING CHANGE: update clients",
            "docs: document migration\n\nClients need to migrate.\n\nBREAKING-CHANGE: update clients",
            "fix: remove endpoint\r\n\r\nRefs #42\r\nBREAKING CHANGE: update clients\r\n" +
                "New endpoints require credentials.\r\nReviewed-by: release team\r\n",
            "feat(api)!: remove endpoint\n\nBREAKING CHANGE: update clients",
            "fix: update\n\nBREAKING CHANGE: update clients\n\nExisting clients need credentials.",
            "fix: update\n\nReviewed-by: release team\n  second reviewer\nBREAKING CHANGE: migrate clients",
        )
    }) exercise {
        messages.map(classifier::classify)
    } verify { result ->
        result.assertIsEqualTo(messages.map { SemverType.Major })
    }

    @Test
    fun defaultsToSubjectForTheSameUnifiedPattern() = setup(object {
        val subjectOnly = CommitSubjectClassifier(
            major = Regex("BIG"),
            minor = Regex("MID"),
            patch = Regex("FIX"),
            none = Regex("NONE"),
            unified = Regex(CONVENTIONAL_VERSION_PATTERN),
        )
    }) exercise {
        subjectOnly.classify("fix: update\n\nBREAKING CHANGE: update clients")
    } verify { result ->
        result.assertIsEqualTo(SemverType.Patch)
    }

    @Test
    fun ignoresLookalikesOutsideBreakingFooters() = setup(object {
        val messages = listOf(
            "fix: update examples\nBREAKING CHANGE: missing paragraph separator",
            "fix: update examples\n\nThis paragraph discusses release notes.\nBREAKING CHANGE: example",
            "fix: update examples\n\nExample follows:\nBREAKING CHANGE: example\n\nReviewed-by: release team",
            "fix: update examples\n\n> BREAKING CHANGE: quote",
            "fix: update examples\n\nRefs: #42\nbreaking-change: lowercase example",
            "fix: update examples\n\nBREAKING-CHANGE #42",
        )
    }) exercise {
        messages.map(classifier::classify)
    } verify { result ->
        result.assertIsEqualTo(messages.map { SemverType.Patch })
    }
}
