@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

class WorkCardFieldTest {
    @Test
    fun settingsMustNameExactlyOneSource() = setup(object {
        val invalidSettings = listOf(
            "both sources" to Triple("Time", "x", "estimate"),
            "no source" to Triple(null, null, null),
            "section without pattern" to Triple("Time", null, null),
            "pattern without section" to Triple(null, "x", null),
        )
    }) exercise {
        invalidSettings.map { (case, settings) ->
            val (section, pattern, frontmatterKey) = settings
            case to runCatching { WorkCardField.from("estimate", "none", section, pattern, frontmatterKey) }
                .exceptionOrNull()?.message
        }
    } verify { failures ->
        failures.assertIsEqualTo(
            invalidSettings.map { (case) ->
                case to "Work card field 'estimate' needs either frontmatterKey, or both section and pattern."
            },
        )
    }

    @Test
    fun frontmatterKeyOrSectionPatternBuildsTheirSource() = setup(object {
    }) exercise {
        listOf(
            WorkCardField.from("estimate", "none", section = null, pattern = null, frontmatterKey = "estimate"),
            WorkCardField.from("estimate", "none", section = "Time", pattern = "x", frontmatterKey = null),
        ).map { it.source.toString() }
    } verify { sources ->
        sources.assertIsEqualTo(
            listOf(
                WorkCardFieldSource.FrontmatterKey("estimate").toString(),
                WorkCardFieldSource.SectionPattern("Time", Regex("x")).toString(),
            ),
        )
    }
}
