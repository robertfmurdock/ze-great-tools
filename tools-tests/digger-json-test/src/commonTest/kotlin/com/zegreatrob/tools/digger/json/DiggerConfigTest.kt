@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.digger.json

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

class DiggerConfigTest {
    @Test
    fun diggerFileOverridesSharedStoryIdRegex() = setup(object {
        val files = mapOf(
            ".digger" to """{"storyIdRegex":"(?<storyId>TICKET-[0-9]+)"}""",
            ".zgt" to """{"storyIdRegex":"(?<storyId>login)"}""",
        )
    }) exercise {
        loadDiggerConfig(files::get)
    } verify { config ->
        config.storyIdRegex.assertIsEqualTo("(?<storyId>TICKET-[0-9]+)")
    }

    @Test
    fun diggerFileOverridesTaggerMinorRegex() = setup(object {
        val files = mapOf(
            ".digger" to """{"minorRegex":"feat:"}""",
            ".tagger" to """{"minorRegex":"bug:"}""",
        )
    }) exercise {
        loadDiggerConfig(files::get)
    } verify { config ->
        config.minorRegex.assertIsEqualTo("feat:")
    }

    @Test
    fun taggerFileOverridesSharedMinorRegex() = setup(object {
        val files = mapOf(
            ".tagger" to """{"minorRegex":"feat:"}""",
            ".zgt" to """{"minorRegex":"bug:"}""",
        )
    }) exercise {
        loadDiggerConfig(files::get)
    } verify { config ->
        config.minorRegex.assertIsEqualTo("feat:")
    }
}
