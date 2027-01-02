package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class SelectiveInputsTest {
    @Test
    fun `an unchanged digest at another path cannot replace a missing planned input`() = setup(object {
        val missing = ":plugins:plugin specs/one.txt"
        val retained = ":plugins:plugin specs/two.txt\tsame"
        val planned = listOf(retained, "$missing\tsame")
    }) exercise {
        runCatching { verifySelectiveInputs(planned, listOf(retained)) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Stale selective publication plan: $missing. Run planSelectivePublication again.")
    }
}
