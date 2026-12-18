@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.core.MessageDigger
import kotlin.test.Test

class MessageDiggerRegexOptionsTest {
    @Test
    fun subjectAnchorsDoNotImplicitlyMatchAfterUnicodeLineSeparators() = setup(object {
        val messageDigger = MessageDigger(minorRegex = Regex("^feat:"))
    }) exercise {
        messageDigger.digIntoMessage("fix typo\u0085feat: example")
    } verify { result ->
        result.semver.assertIsEqualTo(null)
    }

    @Test
    fun semverRegexKeepsItsOwnOptions() = setup(object {
        val messageDigger = MessageDigger(minorRegex = Regex("[feat]", RegexOption.LITERAL))
    }) exercise {
        messageDigger.digIntoMessage("fix typo")
    } verify { result ->
        result.semver.assertIsEqualTo(null)
    }

    @Test
    fun storyIdRegexKeepsItsOwnOptions() = setup(object {
        val messageDigger = MessageDigger(
            storyIdRegex = Regex("(?<storyId>TICKET - [0-9]+)", RegexOption.COMMENTS),
        )
    }) exercise {
        messageDigger.digIntoMessage("TICKET-80 improve login")
    } verify { result ->
        result.storyIds.assertIsEqualTo(listOf("TICKET-80"))
    }
}
