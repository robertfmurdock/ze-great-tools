package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.api.GradleException
import kotlin.test.Test

class FingerprintWarningsTest {
    @Test
    fun warningIsLoggedAndWorkContinuesByDefault() = setup(object {
        val logged = mutableListOf<String>()
        val warnings = FingerprintWarnings(escalate = false, log = logged::add)
    }) exercise {
        warnings.report("Synthetic warning.")
        runCatching { warnings.failIfEscalated() }
    } verify { result ->
        result.isSuccess.assertIsEqualTo(true)
        logged.assertIsEqualTo(listOf("WARNING: Synthetic warning."))
    }

    @Test
    fun reportedWarningsFailTheWorkAfterLoggingWhenWarningsAreErrors() = setup(object {
        val logged = mutableListOf<String>()
        val warnings = FingerprintWarnings(escalate = true, log = logged::add)
    }) exercise {
        warnings.report("First synthetic warning.")
        warnings.report("Second synthetic warning.")
        runCatching { warnings.failIfEscalated() }
    } verify { result ->
        val failure = result.exceptionOrNull()
        (failure is GradleException).assertIsEqualTo(true, "$failure")
        failure?.message.assertIsEqualTo(
            "Warnings are errors because warningsAsErrors is enabled. Resolve the warnings above or set warningsAsErrors to false.",
        )
        logged.assertIsEqualTo(listOf("WARNING: First synthetic warning.", "WARNING: Second synthetic warning."))
    }

    @Test
    fun workWithoutWarningsSucceedsWhenWarningsAreErrors() = setup(object {
        val warnings = FingerprintWarnings(escalate = true, log = {})
    }) exercise {
        runCatching { warnings.failIfEscalated() }
    } verify { result ->
        result.isSuccess.assertIsEqualTo(true)
    }
}
