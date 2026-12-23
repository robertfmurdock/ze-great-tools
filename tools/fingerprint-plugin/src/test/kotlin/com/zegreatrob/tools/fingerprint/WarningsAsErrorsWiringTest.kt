package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.FingerprintPlugin
import com.zegreatrob.tools.IndexPublicationFiles
import com.zegreatrob.tools.PublicationFingerprintsTask
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test

class WarningsAsErrorsWiringTest {
    @Test
    fun everyTaskThatReportsWarningsIsOffByDefault() = setup(object {
        val root = rootWithSubproject()
    }) exercise {
        root.warningSettings()
    } verify { settings ->
        settings.assertIsEqualTo(allTasks(false))
    }

    @Test
    fun rootSettingReachesEveryTaskThatReportsWarnings() = setup(object {
        val root = rootWithSubproject()
    }) exercise {
        root.extensions.getByType(FingerprintExtension::class.java).warningsAsErrors.set(true)
        root.warningSettings()
    } verify { settings ->
        settings.assertIsEqualTo(allTasks(true))
    }

    @Test
    fun rootSettingReachesASubprojectThatAppliesThePluginUnlessItSetsItsOwn() = setup(object {
        val root = rootWithSubproject()
        val api = root.project(":api").also { it.pluginManager.apply(FingerprintPlugin::class.java) }
    }) exercise {
        root.extensions.getByType(FingerprintExtension::class.java).warningsAsErrors.set(true)
        val inherited = api.warningSettings()
        api.extensions.getByType(FingerprintExtension::class.java).warningsAsErrors.set(false)
        inherited to api.warningSettings()
    } verify { (inherited, overridden) ->
        val tasks = listOf(":api:generateFingerprint", ":api:indexPublicationFiles")
        inherited.assertIsEqualTo(tasks.associateWith { true })
        overridden.assertIsEqualTo(tasks.associateWith { false })
    }

    private fun rootWithSubproject(): Project {
        val root = ProjectBuilder.builder().withName("root").build()
        ProjectBuilder.builder().withName("api").withParent(root).build()
        root.pluginManager.apply(FingerprintPlugin::class.java)
        return root
    }

    private fun allTasks(value: Boolean) = listOf(
        ":aggregateFingerprints",
        ":api:indexPublicationFiles",
        ":generateFingerprint",
        ":generatePublicationFingerprints",
        ":indexPublicationFiles",
    ).associateWith { value }

    private fun Project.warningSettings() = allprojects.flatMap { project ->
        project.tasks.withType(FingerprintTask::class.java).map { it.path to it.warningsAsErrors.get() } +
            project.tasks.withType(AggregateFingerprintsTask::class.java).map { it.path to it.warningsAsErrors.get() } +
            project.tasks.withType(PublicationFingerprintsTask::class.java).map { it.path to it.warningsAsErrors.get() } +
            project.tasks.withType(IndexPublicationFiles::class.java).map { it.path to it.warningsAsErrors.get() }
    }.toMap().toSortedMap().toMap()
}
