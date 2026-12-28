package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

/** A newer companion plugin can select a newer Work Cards core for an already compiled Work Cards plugin. */
class WorkCardsPluginCompatibilityTest {
    @Test
    fun previousPluginListsWithItsDefaultLinkSetting() = setup(object {
        val cards = listOf(ListedWorkCard("ART-1", 1, "One", WorkCardStatus.ACTIVE, "one.md"))
    }) exercise {
        Class.forName("com.zegreatrob.tools.workcards.ListWorkCardsKt")
            .getMethod(
                "toText\$default",
                List::class.java,
                WorkCardListStatus::class.java,
                Boolean::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Any::class.java,
            )
            .invoke(null, cards, WorkCardListStatus.ACTIVE, false, 2, null) as String
    } verify { report ->
        report.assertIsEqualTo("**Active work cards (1)**\n\n- One · [`one.md`](one.md)")
    }

    @Test
    fun previousPluginCanStillExportItsOwnCommands() = setup(object {
        val commands = listOf("read", "section", "incoming", "active", "archive", "recent", "matching", "suggest", "sample")
    }) exercise {
        Class.forName("com.zegreatrob.tools.workcards.WorkCardsSkillKt")
            .getMethod("workCardsSkill", *Array(9) { String::class.java })
            .invoke(null, *commands.toTypedArray()) as String
    } verify { markdown ->
        markdown.lines().filter { it.startsWith("    ") }.map { it.trim() }.sorted().assertIsEqualTo(commands.sorted())
        markdown.contains("--limit").assertIsEqualTo(false)
    }
}
