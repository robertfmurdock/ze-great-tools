package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.api.GradleException
import kotlin.test.Test

class FingerprintWarningsTest {
    @Test
    fun warningIsLoggedAndTheResultReturnedByDefault() = setup(object {
        val logged = mutableListOf<String>()
    }) exercise {
        FingerprintWarnings.reporting(escalate = false, log = logged::add) {
            it.report("Synthetic warning.")
            "result"
        }
    } verify { result ->
        result.assertIsEqualTo("result")
        logged.assertIsEqualTo(listOf("WARNING: Synthetic warning."))
    }

    @Test
    fun warningsReportedAtAnyPointInTheWorkFailItOnceAllAreLogged() = setup(object {
        val events = mutableListOf<String>()
    }) exercise {
        runCatching {
            FingerprintWarnings.reporting(escalate = true, log = events::add) {
                it.report("First synthetic warning.")
                events += "work"
                it.report("Second synthetic warning.")
            }
        }
    } verify { result ->
        val failure = result.exceptionOrNull()
        (failure is GradleException).assertIsEqualTo(true, "$failure")
        failure?.message.assertIsEqualTo(
            "Warnings escalated to errors because warningsAsErrors is enabled: First synthetic warning.; Second synthetic warning.",
        )
        events.assertIsEqualTo(listOf("WARNING: First synthetic warning.", "work", "WARNING: Second synthetic warning."))
    }

    @Test
    fun workWithoutWarningsReturnsItsResultWhenWarningsAreErrors() = setup(object {}) exercise {
        FingerprintWarnings.reporting(escalate = true, log = {}) { "result" }
    } verify { result ->
        result.assertIsEqualTo("result")
    }
}
