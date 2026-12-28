package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

class GuideTest {
    @Test
    fun skillDistinguishesCurrentWorkFromEarlierCredit() = setup(object {
        val command = cli()
    }) exercise {
        command.test("skill")
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.output.startsWith("---\nname: digger\ndescription: ").assertIsEqualTo(true)
        result.output.lines().filter { it.startsWith("    ") }
            .assertIsEqualTo(listOf("    digger current-contribution-data . --format=json", "    digger release . --tag=v1 --format=json"))
    }

    @Test
    fun guideCommandShowsFitAssessment() = setup(object {
        val command = cli()
    }) exercise {
        command.test("guide")
    } verify { result ->
        assertGuideOutput(result.statusCode, result.output)
    }

    @Test
    fun guidePointsToSettingsFileGenerator() = setup(object {
        val command = cli()
    }) exercise {
        command.test("guide")
    } verify { result ->
        result.output
            .contains(Regex("digger\\s+generate-settings-file\\s+--file"))
            .assertIsEqualTo(true, "Expected guide to show how to generate .digger. Output:\n${result.output}")
    }
}

private val requiredGuidePhrases = listOf(
    "Use Digger when",
    "Do not use Digger when",
    "Workflow philosophy",
    "Best practices",
    "Prerequisites",
    "Regex override contract",
    "First-run workflow",
)

private fun String.toWhitespaceTolerantRegex(): String = trim()
    .split(Regex("\\s+"))
    .joinToString("\\s+") { Regex.escape(it) }

private fun assertGuideOutput(statusCode: Int, output: String) {
    statusCode.assertIsEqualTo(0, "Guide command should exit successfully")
    assertGuideIncludesRequiredPhrases(output)
}

internal fun assertGuideIncludesRequiredPhrases(output: String) = requiredGuidePhrases.forEach { phrase ->
    output
        .contains(Regex(phrase.toWhitespaceTolerantRegex()))
        .assertIsEqualTo(true, "Expected guide output to include phrase: $phrase")
}
