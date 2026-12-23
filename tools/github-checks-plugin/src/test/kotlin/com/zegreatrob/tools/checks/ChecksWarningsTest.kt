package com.zegreatrob.tools.checks

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.api.GradleException
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import kotlin.test.Test

class ChecksWarningsTest {
    @Test
    fun warningIsLoggedAndTheBuildContinuesByDefault() = setup(object {
        val logger = RecordingLogger()
        val warnings = ChecksWarnings.fromEnvironment(emptyMap(), logger)
    }) exercise {
        warnings.report("Synthetic warning.")
        runCatching { warnings.failIfEscalated() }
    } verify { result ->
        result.isSuccess.assertIsEqualTo(true)
        warnings.escalated.assertIsEqualTo(false)
        logger.warned.assertIsEqualTo(listOf("WARNING: Synthetic warning."))
    }

    @Test
    fun warningFailsTheBuildAtCompletionWhenWarningsAreErrors() = setup(object {
        val logger = RecordingLogger()
        val warnings = ChecksWarnings.fromEnvironment(mapOf("GRADLE_CHECKS_WARNINGS_AS_ERRORS" to "true"), logger)
    }) exercise {
        warnings.report("First synthetic warning.")
        warnings.report("Second synthetic warning.")
        runCatching { warnings.failIfEscalated() }
    } verify { result ->
        val failure = result.exceptionOrNull()
        (failure is GradleException).assertIsEqualTo(true, "$failure")
        failure?.message.assertIsEqualTo(
            "Warnings escalated to errors because GRADLE_CHECKS_WARNINGS_AS_ERRORS is enabled: " +
                "First synthetic warning.; Second synthetic warning.",
        )
        warnings.escalated.assertIsEqualTo(true)
        logger.warned.assertIsEqualTo(listOf("WARNING: First synthetic warning.", "WARNING: Second synthetic warning."))
    }

    @Test
    fun finishingTheCheckFailsTheBuildOnlyWhenWarningsAreErrors() = setup(object {
        val settings = listOf(emptyMap(), mapOf("GRADLE_CHECKS_WARNINGS_AS_ERRORS" to "true"))
    }) exercise {
        settings.map { environment ->
            val warnings = ChecksWarnings.fromEnvironment(environment, RecordingLogger())
            warnings.report("Synthetic warning.")
            runCatching { finishCheck(reporter = null, warnings = warnings, failure = null) }.isFailure
        }
    } verify { failed ->
        failed.assertIsEqualTo(listOf(false, true))
    }

    @Test
    fun invalidTargetReportsThatChecksAreDisabled() = setup(object {
        val logger = RecordingLogger()
        val warnings = ChecksWarnings.fromEnvironment(emptyMap(), logger)
        val environment = mapOf("GRADLE_CHECKS_TOKEN" to "token", "GRADLE_CHECKS_REPOSITORY" to "not a repository")
    }) exercise {
        ChecksClient.fromEnvironment(environment, warnings)
    } verify { client ->
        client.assertIsEqualTo(null)
        logger.warned.assertIsEqualTo(
            listOf("WARNING: GitHub Checks disabled. Check GRADLE_CHECKS_REPOSITORY, GRADLE_CHECKS_SHA and GRADLE_CHECKS_API."),
        )
    }
}

/** Stands in for a build that shows warnings. */
internal class RecordingLogger : Logger by Logging.getLogger(RecordingLogger::class.java) {
    val warned = mutableListOf<String>()

    override fun isWarnEnabled() = true

    override fun warn(message: String) {
        warned += message
    }
}
