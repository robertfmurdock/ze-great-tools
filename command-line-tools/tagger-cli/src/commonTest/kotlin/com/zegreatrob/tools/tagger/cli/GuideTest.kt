package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

class GuideTest {
    @Test
    fun skillExportsOnlyTheReadOnlyVersionQuery() = setup(object {
        val command = cli()
    }) exercise {
        command.test("skill")
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.output.startsWith("---\nname: tagger\ndescription: ").assertIsEqualTo(true)
        result.output.lines().filter { it.startsWith("    ") }
            .assertIsEqualTo(listOf("    tagger calculate-version --format=json"))
    }

    @Test
    fun guideCommandShowsFitAssessment() = setup(object {
        val command = cli()
    }) exercise {
        command.test("guide")
    } verify { result ->
        result.output.contains("Use Tagger when").assertIsEqualTo(true)
        result.output.contains("Do not use Tagger when").assertIsEqualTo(true)
        result.output.contains("https://github.com").assertIsEqualTo(true, "Guide should include GitHub docs link")
    }
}
