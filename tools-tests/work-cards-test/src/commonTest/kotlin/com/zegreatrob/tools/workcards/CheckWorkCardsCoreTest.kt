package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.CheckWorkCardsTestSpec.Rule
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import kotlin.test.Test

class CheckWorkCardsCoreTest : CheckWorkCardsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun checkCards(fields: List<Field>, rules: List<Rule>): String = WorkCardLayout(WorkspaceFile(workspace.path), "agents.d/work", "agents.d/work_completed")
        .checkWorkCards(
            fields.map { WorkCardField.from(it.name, it.missing, it.section, it.pattern, it.frontmatterKey) },
            rules.map { WorkCardRule(it.field, it.onMissing, it.status, it.reason, it.fromId) },
        ).toJson()

    @Test
    fun rejectsCutoffsThatCannotIdentifyACard() = setup(object {
        val invalid = listOf("ART-+30", "30", "ART-2147483648")
    }) exercise {
        invalid.map { id ->
            runCatching { WorkCardRule("review", "warn", "archived", "Name the reviewer.", fromId = id) }
                .exceptionOrNull()?.message
        }
    } verify { errors ->
        errors.assertIsEqualTo(invalid.map { "Invalid fromId '$it'. Use a card ID such as ART-30." })
    }
}
