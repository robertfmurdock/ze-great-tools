package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import kotlin.test.Test
import kotlin.test.assertEquals

class CliYarnTest {
    private val lock = """
        # yarn lockfile v1


        "@example/runtime@1":
          version "1.0.0"
          dependencies:
            helper "^2"

        helper@^2, helper@^2.0:
          version "2.0.0"

        minimatch@^11:
          version "11.0.31"
    """.trimIndent()

    @Test
    fun updatingOnlyTheTestRunnerDependencyKeepsTheCommandInputs() = setup(object {
        val command = """{"dependencies":{"@example/runtime":"1"}}"""
        val updated = lock.replace("11.0.31", "11.0.33")
    }) exercise {
        cliYarnInputs(command, lock) to cliYarnInputs(command, updated)
    } verify { (original, current) ->
        assertEquals(original, current)
    }

    @Test
    fun changingATransitiveDependencySelectsOnlyItsConsumer() = setup(object {
        val commands = mapOf(
            "tagger" to """{"dependencies":{"@example/runtime":"1"}}""",
            "digger" to """{"dependencies":{"minimatch":"^11"}}""",
            "work-cards" to """{"dependencies":{}}""",
        )
        val updated = lock.replace("2.0.0", "2.0.1")
    }) exercise {
        commands.filterValues { cliYarnInputs(it, lock) != cliYarnInputs(it, updated) }.keys
    } verify { changed ->
        assertEquals(setOf("tagger"), changed)
    }

    @Test
    fun ambiguousResolutionKeepsTheWholeLockAsEvidence() = setup(object {
        val command = """{"dependencies":{"@example/runtime":"1"}}"""
        val ambiguous = lock + "\n\nhelper@^2:\n  version \"2.1.0\""
    }) exercise {
        cliYarnInputs(command, ambiguous)
    } verify { inputs ->
        assertEquals(ambiguous, inputs)
    }
}
