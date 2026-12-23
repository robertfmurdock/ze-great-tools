package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.FingerprintPlugin
import com.zegreatrob.tools.IndexPublicationFiles
import com.zegreatrob.tools.PublicationFingerprintsTask
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.provider.ListProperty
import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test

// A synthetic warning keeps these tests independent of any particular production warning.
class WarningsAsErrorsEscalationTest {
    private val escalation = "Warnings are errors because warningsAsErrors is enabled. Resolve the warnings above or set warningsAsErrors to false."

    @Test
    fun everyTaskThatReportsWarningsFailsOnAWarningWhenWarningsAreErrors() = setup(object {
        val root = rootWithSyntheticWarnings(warningsAsErrors = true)
    }) exercise {
        root.warningTasks().mapValues { (_, task) -> task.runActions() }
    } verify { failures ->
        failures.assertIsEqualTo(everyTask(escalation))
    }

    @Test
    fun everyTaskThatReportsWarningsContinuesPastAWarningByDefault() = setup(object {
        val root = rootWithSyntheticWarnings(warningsAsErrors = false)
    }) exercise {
        root.warningTasks().mapValues { (_, task) -> task.runActions() }
    } verify { failures ->
        failures.assertIsEqualTo(everyTask<String?>(null))
    }

    private fun <T> everyTask(outcome: T) = listOf(
        ":aggregateFingerprints",
        ":generateFingerprint",
        ":generatePublicationFingerprints",
        ":indexPublicationFiles",
    ).associateWith { outcome }

    private fun rootWithSyntheticWarnings(warningsAsErrors: Boolean): Project {
        val root = ProjectBuilder.builder().withName("root").build()
        root.pluginManager.apply(FingerprintPlugin::class.java)
        root.extensions.getByType(FingerprintExtension::class.java).warningsAsErrors.set(warningsAsErrors)
        root.warningTasks().values.forEach { it.configurationWarnings().set(listOf("Synthetic warning")) }
        return root
    }

    // In dependency order, so each task finds the files it reads.
    private fun Project.warningTasks(): Map<String, Task> = (
        tasks.withType(IndexPublicationFiles::class.java) +
            tasks.withType(PublicationFingerprintsTask::class.java) +
            tasks.withType(FingerprintTask::class.java) +
            tasks.withType(AggregateFingerprintsTask::class.java)
        ).associateBy { it.path }

    private fun Task.configurationWarnings(): ListProperty<String> = when (this) {
        is FingerprintTask -> configurationWarnings
        is AggregateFingerprintsTask -> configurationWarnings
        is PublicationFingerprintsTask -> configurationWarnings
        is IndexPublicationFiles -> configurationWarnings
        else -> error("$path does not report warnings")
    }

    // Gradle creates output directories before running actions.
    private fun Task.runActions(): String? = runCatching {
        outputs.files.forEach { it.parentFile.mkdirs() }
        actions.forEach { it.execute(this) }
    }.exceptionOrNull()?.message
}
