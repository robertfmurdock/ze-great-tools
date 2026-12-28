package com.zegreatrob.tools.dashboard

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.VerificationType
import org.gradle.api.configuration.BuildFeatures
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.testing.AbstractTestTask
import javax.inject.Inject

private const val PROJECT_COUNTS_TYPE = "dashboard-project-test-counts"

abstract class DashboardTestSummaryExtension {
    abstract val reports: ConfigurableFileCollection
    abstract val includedCounts: ConfigurableFileCollection
}

class DashboardTestSummaryPlugin @Inject constructor(private val features: BuildFeatures) : Plugin<Project> {
    override fun apply(project: Project) {
        val options = project.extensions.create("dashboardTestSummary", DashboardTestSummaryExtension::class.java)
        val projectCounts = configureProject(project, options)
        if (project == project.rootProject) {
            if (!features.isolatedProjects.active.get()) {
                project.subprojects { it.pluginManager.apply(DashboardTestSummaryPlugin::class.java) }
            }
            configureBuild(project, options, projectCounts)
        }
    }
}

private fun configureProject(project: Project, options: DashboardTestSummaryExtension) = with(project) {
    val tests = tasks.withType(AbstractTestTask::class.java)
    val projectCounts = tasks.register("collectDashboardProjectTestCounts", CollectJUnitCounts::class.java) { task ->
        task.reportFiles.from(options.reports)
        task.testOutputDirectories.from(
            provider {
                tests.filter { it.enabled && it.reports.junitXml.required.get() }
                    .map { test ->
                        val testTask = tasks.named(test.name, AbstractTestTask::class.java)
                        files(testTask.flatMap { it.reports.junitXml.outputLocation.locationOnly }).builtBy(testTask)
                    }
            },
        )
        task.countsFile.set(layout.buildDirectory.file("dashboard/project-test-counts.json"))
    }
    val countsFile = projectCounts.flatMap { it.countsFile }
    configurations.consumable("dashboardProjectTestCountsElements") { configuration ->
        configuration.verificationVariant(project, PROJECT_COUNTS_TYPE)
        configuration.outgoing.artifact(countsFile)
    }
    countsFile
}

private fun configureBuild(project: Project, options: DashboardTestSummaryExtension, projectCounts: Provider<RegularFile>) = with(project) {
    val localCounts = collectBuildCounts(projectCounts)
    tasks.register("dashboardTestSummaryCounts", MergeJUnitCounts::class.java) { task ->
        task.countsFiles.from(localCounts)
        task.countsFiles.from(options.includedCounts)
        task.countsFile.set(layout.buildDirectory.file("dashboard/build-test-counts.json"))
    }
    registerSummary(localCounts, options.includedCounts)
}

private fun Project.collectBuildCounts(rootCounts: Provider<RegularFile>): Provider<RegularFile> {
    val scope = configurations.dependencyScope("dashboardProjects").get()
    subprojects.forEach { child ->
        dependencies.add(scope.name, dependencies.project(mapOf("path" to child.path)))
    }
    val childCounts = verificationInputs("dashboardProjectTestCounts", PROJECT_COUNTS_TYPE, scope)
    return tasks.register("collectDashboardBuildTestCounts", MergeJUnitCounts::class.java) { task ->
        task.countsFiles.from(rootCounts, childCounts)
        task.countsFile.set(layout.buildDirectory.file("dashboard/build-test-counts.json"))
    }.flatMap { it.countsFile }
}

private fun Project.registerSummary(localCounts: Provider<RegularFile>, includedCounts: ConfigurableFileCollection) {
    val summaryPath = layout.buildDirectory.file("dashboard/test-summary.json")
    val clearSummary = tasks.register("clearDashboardTestSummary", Delete::class.java) {
        it.group = "reporting"
        it.description = "Clears the aggregate JUnit test summary"
        it.delete(summaryPath)
    }
    tasks.register("dashboardTestSummary", WriteDashboardTestSummary::class.java) { task ->
        task.group = "reporting"
        task.description = "Write aggregate JUnit test counts to dashboard/test-summary.json under the build directory for Ze Great Dashboard."
        task.dependsOn(clearSummary)
        task.countsFiles.from(localCounts, includedCounts)
        task.githubActions.convention(providers.environmentVariable("GITHUB_ACTIONS").map(String::toBoolean).orElse(false))
        task.runId.convention(providers.environmentVariable("GITHUB_RUN_ID"))
        task.runAttempt.convention(providers.environmentVariable("GITHUB_RUN_ATTEMPT"))
        task.headSha.convention(providers.environmentVariable("GITHUB_SHA"))
        task.summaryFile.set(summaryPath)
    }
}

private fun Project.verificationInputs(name: String, type: String, scope: Configuration): Configuration = configurations.resolvable(name) {
    it.extendsFrom(scope)
    it.verificationVariant(this, type)
}.get()

private fun Configuration.verificationVariant(project: Project, type: String) {
    attributes.attribute(Category.CATEGORY_ATTRIBUTE, project.objects.named(Category::class.java, Category.VERIFICATION))
    attributes.attribute(VerificationType.VERIFICATION_TYPE_ATTRIBUTE, project.objects.named(VerificationType::class.java, type))
}
