package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.fingerprint.row
import org.junit.jupiter.api.Test

class SelectiveInputsTest {
    @Test
    fun `an unchanged digest at another path cannot replace a missing planned input`() = setup(object {
        val missing = ":plugins:plugin specs/one.txt"
        val retained = row(":plugins:plugin specs/two.txt", "same")
        val planned = listOf(retained, row(missing, "same"))
    }) exercise {
        runCatching { verifySelectiveInputs(planned, listOf(retained)) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Stale selective publication plan: $missing. Run planSelectivePublication again.")
    }
}
