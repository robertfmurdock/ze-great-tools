package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.api.GradleException
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import kotlin.test.Test

class FingerprintWarningsTest {
    @Test
    fun warningIsLoggedAndTheResultReturnedByDefault() = setup(object {
        val logger = RecordingLogger()
    }) exercise {
        FingerprintWarnings.reporting(escalate = false, logger = logger) {
            it.report("Synthetic warning.")
            "result"
        }
    } verify { result ->
        result.assertIsEqualTo("result")
        logger.events.assertIsEqualTo(listOf("warn WARNING: Synthetic warning."))
    }

    @Test
    fun warningIsLoggedAsAnErrorWhenQuietBecauseThatReachesStderr() = setup(object {
        val logger = RecordingLogger(quiet = true)
    }) exercise {
        FingerprintWarnings.reporting(escalate = false, logger = logger) { it.report("Synthetic warning.") }
    } verify {
        logger.events.assertIsEqualTo(listOf("error WARNING: Synthetic warning."))
    }

    @Test
    fun warningsReportedAtAnyPointInTheWorkFailItOnceAllAreLogged() = setup(object {
        val logger = RecordingLogger()
    }) exercise {
        runCatching {
            FingerprintWarnings.reporting(escalate = true, logger = logger) {
                it.report("First synthetic warning.")
                logger.events += "work"
                it.report("Second synthetic warning.")
            }
        }
    } verify { result ->
        val failure = result.exceptionOrNull()
        (failure is GradleException).assertIsEqualTo(true, "$failure")
        failure?.message.assertIsEqualTo(
            "Warnings escalated to errors because warningsAsErrors is enabled: First synthetic warning.; Second synthetic warning.",
        )
        logger.events.assertIsEqualTo(listOf("warn WARNING: First synthetic warning.", "work", "warn WARNING: Second synthetic warning."))
    }

    @Test
    fun workWithoutWarningsReturnsItsResultWhenWarningsAreErrors() = setup(object {}) exercise {
        FingerprintWarnings.reporting(escalate = true, logger = RecordingLogger()) { "result" }
    } verify { result ->
        result.assertIsEqualTo("result")
    }

    private class RecordingLogger(private val quiet: Boolean = false) : Logger by Logging.getLogger(RecordingLogger::class.java) {
        val events = mutableListOf<String>()

        override fun isWarnEnabled() = !quiet

        override fun warn(message: String) {
            events += "warn $message"
        }

        override fun error(message: String) {
            events += "error $message"
        }
    }
}
