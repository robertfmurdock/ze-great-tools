package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.core.MessageDigResult
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.core.SemverType
import kotlin.test.Test

class MessageDiggerTest {
    @Test
    fun canGetAllGroupsFromRegex() = setup(object {
        val input =
            "[Cowdog-42] -3- I did that thing\nCo-authored-by: Some Guy <some@guy.io>\nCo-authored-by: Another Guy <another@guy.io>"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = listOf("Cowdog-42"),
                ease = 3,
                coauthors = listOf("some@guy.io", "another@guy.io"),
                semver = null,
            ),
        )
    }

    @Test
    fun onlyCoAuthorsWorksAsIntended() = setup(object {
        val input =
            "I did that thing\nCo-authored-by: Some Guy <some@guy.io>\nCo-authored-by: Another Guy <another@guy.io>"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = listOf("some@guy.io", "another@guy.io"),
                semver = null,
            ),
        )
    }

    @Test
    fun onlyEaseWorksAsIntended() = setup(object {
        val input = "-3- I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = 3,
                coauthors = emptyList(),
                semver = null,
            ),
        )
    }

    @Test
    fun multipleEaseReturnsFirst() = setup(object {
        val input = "-3- -4- -5- I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = 3,
                coauthors = emptyList(),
                semver = null,
            ),
        )
    }

    @Test
    fun onlyStoryWorksAsIntended() = setup(object {
        val input = "[Cowdog-42] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = listOf("Cowdog-42"),
                ease = null,
                coauthors = emptyList(),
                semver = null,
            ),
        )
    }

    @Test
    fun onlyMajorWorksAsIntended() = setup(object {
        val input = "[major] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Major,
            ),
        )
    }

    @Test
    fun onlyMinorWorksAsIntended() = setup(object {
        val input = "[minor] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Minor,
            ),
        )
    }

    @Test
    fun whenIncludingMajorMultipleSemverTagsRespectsLargestOne() = setup(object {
        val input = "[minor] [major] [none] [patch] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Major,
            ),
        )
    }

    @Test
    fun whenIncludingMinorMultipleSemverTagsRespectsLargestOne() = setup(object {
        val input = "[minor] [none] [patch] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Minor,
            ),
        )
    }

    @Test
    fun whenIncludingPatchMultipleSemverTagsRespectsLargestOne() = setup(object {
        val input = "[none] [patch] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Patch,
            ),
        )
    }

    @Test
    fun onlyPatchWorksAsIntended() = setup(object {
        val input = "[patch] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Patch,
            ),
        )
    }

    @Test
    fun onlyNoneWorksAsIntended() = setup(object {
        val input = "[none] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.None,
            ),
        )
    }

    @Test
    fun givenAlternateMajorRegexWillCorrectlyIdentityTags() = setup(object {
        val messageDigger =
            MessageDigger(
                majorRegex = Regex("\\(.*big.*\\)"),
            )
        val input = "commit (big) 2"
    }) exercise {
        messageDigger.digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Major,
            ),
        )
    }

    @Test
    fun givenAlternateMinorRegexWillCorrectlyIdentityTags() = setup(object {
        val messageDigger =
            MessageDigger(
                minorRegex = Regex("\\(.*middle.*\\)"),
            )
        val input = "commit (middle) 2"
    }) exercise {
        messageDigger.digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Minor,
            ),
        )
    }

    @Test
    fun givenAlternatePatchRegexWillCorrectlyIdentityTags() = setup(object {
        val messageDigger =
            MessageDigger(
                patchRegex = Regex("\\(.*widdle.*\\)"),
            )
        val input = "commit (widdle) 2"
    }) exercise {
        messageDigger.digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Patch,
            ),
        )
    }

    @Test
    fun givenAlternateNoneRegexWillCorrectlyIdentityTags() = setup(object {
        val messageDigger =
            MessageDigger(
                noneRegex = Regex("\\(no\\)"),
            )
        val input = "commit (no) 2"
    }) exercise {
        messageDigger.digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = emptyList(),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.None,
            ),
        )
    }

    @Test
    fun multipleStoryIdsAreAllReturnedInMessageOrderWithoutRepeats() = setup(object {
        val input = "[Cowdog-42] [otherStuff] [Cowdog-42] [Eeeeee] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.storyIds.assertIsEqualTo(listOf("Cowdog-42", "otherStuff", "Eeeeee"))
    }

    @Test
    @Suppress("DEPRECATION")
    fun deprecatedStoryIdIsTheFirstStoryId() = setup(object {
        val input = "[Cowdog-42] [otherStuff] I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.storyId.assertIsEqualTo("Cowdog-42")
    }

    @Test
    fun defaultStoryIdPatternReadsOnlyTheSubject() = setup(object {
        val input = "[TOOL-1] [TOOL-2] change\n\nSee [docs](url), mark [x] done, and follow [TOOL-3]."
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.storyIds.assertIsEqualTo(listOf("TOOL-1", "TOOL-2"))
    }

    @Test
    fun customStoryIdPatternReadsTheWholeMessage() = setup(object {
        val digger = MessageDigger(storyIdRegex = Regex("\\[(?<storyId>.*?)\\]"))
        val input = "[TOOL-1] change\n\nSee [docs](url) and follow [TOOL-3]."
    }) exercise {
        digger.digIntoMessage(input)
    } verify { result ->
        result.storyIds.assertIsEqualTo(listOf("TOOL-1", "docs", "TOOL-3"))
    }

    @Test
    fun includingStoryIdAndPatchWorksAsExpected() = setup(object {
        val input = "[Cowdog-42] [patch] I did that thing"
    }) exercise {
        MessageDigger(Regex("\\(.*big.*\\)")).digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = listOf("Cowdog-42"),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Patch,
            ),
        )
    }

    @Test
    fun includingMajorAndStoryIdWorksAsExpected() = setup(object {
        val input = "[major] [Cowdog-42]  I did that thing"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(
                storyIds = listOf("Cowdog-42"),
                ease = null,
                coauthors = emptyList(),
                semver = SemverType.Major,
            ),
        )
    }

    @Test
    fun higherPriorityMarkerWinsWhenIndividualPatternsOverlap() = setup(object {
        val digger = MessageDigger(minorRegex = Regex("ab"), majorRegex = Regex("bc"))
    }) exercise {
        digger.digIntoMessage("abc")
    } verify { result ->
        result.semver.assertIsEqualTo(SemverType.Major)
    }

    @Test
    fun fullMessageVersionAnchorsUseTheSameFlagsForMetadata() = setup(object {
        val digger = MessageDigger(
            versionRegex = Regex("(?<major>^\\[major\\])|(?<minor>MID)|(?<patch>FIX)|(?<none>NOPE)"),
            versionRegexScope = "fullMessage",
            storyIdRegex = Regex("\\[(?<storyId>.*?)\\]"),
        )
    }) exercise {
        digger.digIntoMessage("Update docs\n\n[major] is the story identifier")
    } verify { result ->
        (result.semver to result.storyIds).assertIsEqualTo(null to listOf("major"))
    }

    @Test
    fun versionRegexAloneDecidesSemver() = setup(object {
        val messageDigger = MessageDigger(
            versionRegex = Regex("(?<major>BIG)|(?<minor>MID)|(?<patch>FIX)|(?<none>NOPE)"),
        )
    }) exercise {
        listOf("[major] mid-sized change", "[minor] improve login")
            .map { messageDigger.digIntoMessage(it).semver }
    } verify { result ->
        result.assertIsEqualTo(listOf(SemverType.Minor, null))
    }

    @Test
    fun paddedVersionRegexKeepsOtherMessageTokens() = setup(object {
        val digger = MessageDigger(
            versionRegex = Regex(".*(?<major>\\[major\\])?.*(?<minor>\\[minor\\])?.*(?<patch>\\[patch\\])?.*(?<none>\\[none\\])?.*"),
        )
    }) exercise {
        digger.digIntoMessage("[ABC-123] -3- change\nCo-authored-by: Example <example@example.com>")
    } verify { result ->
        result.assertIsEqualTo(
            MessageDigResult(listOf("ABC-123"), 3, listOf("example@example.com"), null),
        )
    }

    @Test
    fun unifiedVersionPatternKeepsOverlappingStoryId() = setup(object {
        val digger = MessageDigger(
            versionRegex = Regex("(?<major>BIG)|(?<minor>.*MID.*)|(?<patch>FIX)|(?<none>NOPE)"),
        )
    }) exercise {
        digger.digIntoMessage("[ABC-123] MID change")
    } verify { result ->
        (result.storyIds to result.semver).assertIsEqualTo(listOf("ABC-123") to SemverType.Minor)
    }

    @Test
    fun unifiedVersionGroupTakesPrecedenceOverStoryId() = setup(object {
        val digger = MessageDigger(
            versionRegex = Regex("(?<major>BIG)|(?<minor>\\[MID\\])|(?<patch>FIX)|(?<none>NOPE)"),
        )
    }) exercise {
        digger.digIntoMessage("[MID] [ABC-123] change")
    } verify { result ->
        (result.storyIds to result.semver).assertIsEqualTo(listOf("ABC-123") to SemverType.Minor)
    }

    @Test
    fun unifiedVersionGroupInsideStoryMarkerTakesPrecedence() = setup(object {
        val digger = MessageDigger(
            versionRegex = Regex("\\[(?<major>BIG)\\]|\\[(?<minor>MID)\\]|(?<patch>FIX)|(?<none>NOPE)"),
        )
    }) exercise {
        digger.digIntoMessage("[MID] [ABC-123] change")
    } verify { result ->
        (result.storyIds to result.semver).assertIsEqualTo(listOf("ABC-123") to SemverType.Minor)
    }

    @Test
    fun versionRegexWithoutAllGroupsWillFail() = setup(object {
        val badRegex = Regex("(?<major>BIG)|(?<minor>MID)")
    }) exercise {
        kotlin.runCatching { MessageDigger(versionRegex = badRegex) }.exceptionOrNull()
    } verify { result ->
        result?.message.assertIsEqualTo(
            "VersionRegex must include groups named 'major', 'minor', 'patch', and 'none'. The regex was: ${badRegex.pattern}",
        )
    }

    @Test
    fun greedyStoryIdRegexStillFindsStoryAfterSemverMarker() = setup(object {
        val messageDigger = MessageDigger(storyIdRegex = Regex("\\[(?<storyId>.*)\\]"))
    }) exercise {
        messageDigger.digIntoMessage("[patch] [ABC-123] fix")
    } verify { result ->
        (result.semver to result.storyIds)
            .assertIsEqualTo(SemverType.Patch to listOf("ABC-123"))
    }

    @Test
    fun easeMarkerInsideStoryIdIsNotEase() = setup(object {
        val input = "[ABC-3-] fix"
    }) exercise {
        MessageDigger().digIntoMessage(input)
    } verify { result ->
        (result.storyIds to result.ease)
            .assertIsEqualTo(listOf("ABC-3-") to null)
    }

    @Test
    fun settingStoryRegexWithoutGroupWillFail() = setup(object {
        @Suppress("RegExpRedundantEscape")
        val badRegex = Regex("\\[.*\\]")
    }) exercise {
        kotlin.runCatching { MessageDigger(storyIdRegex = badRegex) }.exceptionOrNull()
    } verify { result ->
        result?.message.assertIsEqualTo(
            "StoryIdRegex must include a storyId group. The regex was: ${badRegex.pattern}",
        )
    }

    @Test
    fun settingEaseRegexWithoutGroupWillFail() = setup(object {
        @Suppress("RegExpRedundantEscape")
        val badRegex = Regex("\\[.*\\]")
    }) exercise {
        kotlin.runCatching { MessageDigger(easeRegex = badRegex) }
            .exceptionOrNull()
    } verify { result ->
        result?.message.assertIsEqualTo(
            "EaseRegex must include an ease group. The regex was: ${badRegex.pattern}",
        )
    }
}
