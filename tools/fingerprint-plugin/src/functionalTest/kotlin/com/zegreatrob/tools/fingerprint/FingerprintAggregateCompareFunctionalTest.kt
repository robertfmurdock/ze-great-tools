package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test

class FingerprintAggregateCompareFunctionalTest : FingerprintFunctionalTestBase() {
    private val plugin = """plugins { id("com.zegreatrob.tools.fingerprint") }"""
    private val expected = "expected/aggregate-fingerprint.txt"
    private val configured = """
        $plugin
        fingerprintConfig { compareToFile.set(layout.projectDirectory.file("$expected")) }
    """

    @Test
    fun `matching the configured aggregate prints a successful shell indicator`() = setup(object {}) {
        writeProject("sample", configured)
        saveCurrentAggregate()
    } exercise {
        gradle(testProjectDir, "compareAggregateFingerprints", "--no-configuration-cache")
    } verify { result ->
        result.task(":compareAggregateFingerprints")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        result.indicators().assertIsEqualTo(listOf("FINGERPRINT_MATCH=true"), result.output)
    }

    @Test
    fun `a different configured aggregate prints a negative shell indicator and fails`() = setup(object {}) {
        writeProject("sample", configured)
        writeProjectFile(expected, "different")
    } exercise {
        gradle(testProjectDir, "compareAggregateFingerprints", "--no-configuration-cache", expectFailure = true)
    } verify { result ->
        result.task(":aggregateFingerprints")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        result.task(":compareAggregateFingerprints")?.outcome.assertIsEqualTo(TaskOutcome.FAILED)
        result.indicators().assertIsEqualTo(listOf("FINGERPRINT_MATCH=false"), result.output)
    }

    @Test
    fun `fingerprintCompareToFile supplies the matching aggregate without DSL configuration`() = setup(object {}) {
        writeProject("sample", plugin)
        saveCurrentAggregate()
    } exercise {
        gradle(testProjectDir, "compareAggregateFingerprints", "--no-configuration-cache", "-PfingerprintCompareToFile=$expected")
    } verify { result ->
        result.task(":compareAggregateFingerprints")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        result.indicators().assertIsEqualTo(listOf("FINGERPRINT_MATCH=true"), result.output)
    }

    private fun saveCurrentAggregate() {
        val result = gradle(testProjectDir, "aggregateFingerprints", "--no-configuration-cache")
        check(result.task(":aggregateFingerprints")?.outcome == TaskOutcome.SUCCESS) { result.output }
        aggregateFingerprintFile(testProjectDir).copyTo(fileUnderProject(expected))
    }

    private fun BuildResult.indicators() = output.lines().map { it.trim() }.filter { it.startsWith("FINGERPRINT_MATCH=") }
}
