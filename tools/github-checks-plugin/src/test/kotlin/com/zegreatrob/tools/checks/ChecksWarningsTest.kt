package com.zegreatrob.tools.checks

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.api.GradleException
import kotlin.test.Test

class ChecksWarningsTest {
    @Test
    fun warningIsLoggedAndTheBuildContinuesByDefault() = setup(object {
        val logged = mutableListOf<String>()
        val warnings = ChecksWarnings.fromEnvironment(emptyMap(), logged::add)
    }) exercise {
        warnings.report("Synthetic warning.")
        runCatching { warnings.failIfEscalated() }
    } verify { result ->
        result.isSuccess.assertIsEqualTo(true)
        warnings.escalated.assertIsEqualTo(false)
        logged.assertIsEqualTo(listOf("WARNING: Synthetic warning."))
    }

    @Test
    fun warningFailsTheBuildAtCompletionWhenWarningsAreErrors() = setup(object {
        val logged = mutableListOf<String>()
        val warnings = ChecksWarnings.fromEnvironment(mapOf("GRADLE_CHECKS_WARNINGS_AS_ERRORS" to "true"), logged::add)
    }) exercise {
        warnings.report("First synthetic warning.")
        warnings.report("Second synthetic warning.")
        runCatching { warnings.failIfEscalated() }
    } verify { result ->
        val failure = result.exceptionOrNull()
        (failure is GradleException).assertIsEqualTo(true, "$failure")
        failure?.message.assertIsEqualTo(
            "Warnings are errors because GRADLE_CHECKS_WARNINGS_AS_ERRORS is enabled. " +
                "Resolve the warnings above or set GRADLE_CHECKS_WARNINGS_AS_ERRORS to false.",
        )
        warnings.escalated.assertIsEqualTo(true)
        logged.assertIsEqualTo(listOf("WARNING: First synthetic warning.", "WARNING: Second synthetic warning."))
    }

    @Test
    fun finishingTheCheckFailsTheBuildOnlyWhenWarningsAreErrors() = setup(object {
        val settings = listOf(emptyMap(), mapOf("GRADLE_CHECKS_WARNINGS_AS_ERRORS" to "true"))
    }) exercise {
        settings.map { environment ->
            val warnings = ChecksWarnings.fromEnvironment(environment) {}
            warnings.report("Synthetic warning.")
            runCatching { finishCheck(reporter = null, warnings = warnings, failure = null) }.isFailure
        }
    } verify { failed ->
        failed.assertIsEqualTo(listOf(false, true))
    }

    @Test
    fun invalidTargetReportsThatChecksAreDisabled() = setup(object {
        val logged = mutableListOf<String>()
        val warnings = ChecksWarnings.fromEnvironment(emptyMap(), logged::add)
        val environment = mapOf("GRADLE_CHECKS_TOKEN" to "token", "GRADLE_CHECKS_REPOSITORY" to "not a repository")
    }) exercise {
        ChecksClient.fromEnvironment(environment, warnings)
    } verify { client ->
        client.assertIsEqualTo(null)
        logged.assertIsEqualTo(
            listOf("WARNING: GitHub Checks disabled. Check GRADLE_CHECKS_REPOSITORY, GRADLE_CHECKS_SHA and GRADLE_CHECKS_API."),
        )
    }

    @Test
    fun escalatedWarningsConcludeASuccessfulBuildAsFailed() = setup(object {
        val cases = listOf(null to false, null to true, IllegalStateException() to false)
    }) exercise {
        cases.map { (failure, escalated) -> conclusion(failure, escalated) }
    } verify { conclusions ->
        conclusions.assertIsEqualTo(listOf("success", "failure", "failure"))
    }
}
