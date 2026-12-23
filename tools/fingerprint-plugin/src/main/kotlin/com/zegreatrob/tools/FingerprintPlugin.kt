package com.zegreatrob.tools

import com.zegreatrob.tools.fingerprint.AggregateFingerprintsTask
import com.zegreatrob.tools.fingerprint.CompareAggregateFingerprintsTask
import com.zegreatrob.tools.fingerprint.CompareProjectFingerprintsTask
import com.zegreatrob.tools.fingerprint.ConventionUse
import com.zegreatrob.tools.fingerprint.FingerprintExtension
import com.zegreatrob.tools.fingerprint.FingerprintTask
import com.zegreatrob.tools.fingerprint.OMITTED_PUBLICATION_MANIFEST
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.VerificationType
import org.gradle.api.configuration.BuildFeatures
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.file.SourceDirectorySet
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.TaskAction
import org.gradle.jvm.tasks.Jar
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.net.URI
import javax.inject.Inject

/**
 * Apply at the root to fingerprint the whole build. With Isolated Projects, also apply
 * com.zegreatrob.tools.fingerprint in each subproject selected for production inputs or publications.
 */
class FingerprintPlugin @Inject constructor(private val features: BuildFeatures) : Plugin<Project> {
    override fun apply(project: Project) {
        val publicationProjectsUse = ConventionUse()
        val extension = createExtension(project, publicationProjectsUse)
        if (!project.isRoot()) {
            project.pluginManager.apply(FingerprintInputsPlugin::class.java)
        } else if (!features.isolatedProjects.active.get()) {
            project.subprojects {
                it.pluginManager.apply(FingerprintInputsPlugin::class.java)
                it.escalateWarnings(extension)
            }
        }
        project.escalateWarnings(extension)
        val version = resolvePluginVersion(project)
        registerGenerateFingerprintTask(project, version, extension)
        registerRootTasksIfNeeded(project, extension, publicationProjectsUse)
    }

    private fun registerRootTasksIfNeeded(project: Project, extension: FingerprintExtension, publicationProjectsUse: ConventionUse) {
        if (project.isRoot()) {
            registerRootTasks(project, extension, publicationProjectsUse)
        }
    }

    private fun resolvePluginVersion(project: Project) = project.providers.systemProperty("test.plugin.version")
        .orElse(project.provider { this.javaClass.`package`.implementationVersion ?: "development" })

    private fun createExtension(project: Project, publicationProjectsUse: ConventionUse): FingerprintExtension {
        val extension = project.extensions.create("fingerprintConfig", FingerprintExtension::class.java)
        extension.includedProjects.convention(emptySet())
        extension.publicationProjects.convention(publicationProjectsUse.marking(extension.includedProjects))
        extension.warningsAsErrors.convention(project.provider { project.rootWarningsAsErrors() })
        extension.includedBuilds.convention(emptySet())
        extension.compareToFile.convention(project.layout.file(project.providers.gradleProperty("fingerprintCompareToFile").map { project.file(it) }))
        return extension
    }

    /** A subproject that applies the plugin follows the root unless isolation keeps it from reading the root. */
    private fun Project.rootWarningsAsErrors(): Boolean = !isRoot() &&
        !features.isolatedProjects.active.get() &&
        rootProject.extensions.findByType(FingerprintExtension::class.java)?.warningsAsErrors?.get() == true

    private fun registerGenerateFingerprintTask(project: Project, version: org.gradle.api.provider.Provider<String>, extension: FingerprintExtension) {
        project.tasks.register("generateFingerprint", FingerprintTask::class.java) { task ->
            configureGenerateFingerprintTask(task, project, version, extension)
        }
    }

    private fun configureGenerateFingerprintTask(
        task: FingerprintTask,
        project: Project,
        version: org.gradle.api.provider.Provider<String>,
        extension: FingerprintExtension,
    ) {
        task.pluginVersion.set(version)
        task.buildName.set(project.rootProject.buildTreePath.takeUnless { it == ":" } ?: project.rootProject.name)
        task.projectManifest.set(project.layout.buildDirectory.file("local-project-fingerprints.tsv"))
        task.baseDir.set(project.layout.projectDirectory)
        setTaskOutputPaths(task, project)
        addProjectSources(task, project, extension)
    }

    private fun setTaskOutputPaths(task: FingerprintTask, project: Project) {
        task.outputFile.set(project.layout.buildDirectory.file("fingerprint.txt"))
        task.manifestFile.set(project.layout.buildDirectory.file("fingerprint-manifest.log"))
    }

    private fun addProjectSources(task: FingerprintTask, project: Project, extension: FingerprintExtension) {
        if (!project.isRoot()) {
            val included = extension.includedProjects.get()
            if (included.isNotEmpty() && project.name !in included) return
        }
        val local = FingerprintInputs(project.files(), project.files(), project.files())
        configureProjectFingerprints(local, project)
        task.classpath.from(local.classpath)
        task.sources.from(local.sources)
        task.publishedArtifacts.from(local.publishedArtifacts)
        task.ownership.add(project.path)
        local.index(task.ownership)
        if (project.isRoot()) addSelectedProjectInputs(task, project, extension)
    }

    private fun addSelectedProjectInputs(task: FingerprintTask, project: Project, extension: FingerprintExtension) {
        val selected = extension.includedProjects.map { project.resolveInputs(project.selectedPaths(it), "fingerprint-inputs") }
        val indexes = project.files(selected).elements.map { files -> files.flatMap { it.asFile.readLines() } }
        task.ownership.addAll(indexes)
        val entries = indexes.map { lines ->
            lines.filter { '|' in it }.groupBy({ it.substringBefore('|') }, { File(URI(it.substringAfter('|'))) })
        }
        task.classpath.from(entries.map { it[InputKind.CLASSPATH.name].orEmpty() })
        task.sources.from(entries.map { it[InputKind.SOURCE.name].orEmpty() })
        task.publishedArtifacts.from(entries.map { it[InputKind.ARTIFACT.name].orEmpty() })
    }

    private fun registerRootTasks(project: Project, extension: FingerprintExtension, publicationProjectsUse: ConventionUse) {
        val publications = project.registerPublicationFingerprints(extension, publicationProjectsUse)
        project.tasks.register("preparePublicationAudit", PreparePublicationAudit::class.java) { task ->
            task.group = "verification"
            task.description = "Generates the Maven inventory and dry-run publication audit script"
            task.inventory.set(publications.flatMap { it.manifest })
            task.script.set(project.layout.buildDirectory.file("publication-audit.gradle"))
        }
        project.tasks.register("comparePublicationFingerprints", ComparePublicationFingerprintsTask::class.java) { task ->
            task.group = "verification"
            task.description = "Compares a saved Maven publication manifest with the current build or another manifest"
            task.candidate.convention(publications.flatMap { it.manifest })
            task.report.convention(project.layout.buildDirectory.file("publication-comparison.tsv"))
            task.outputs.upToDateWhen { false }
        }
        registerAggregateFingerprintsTask(project, extension)
        project.registerReleaseComparison()
        project.participateInStaging()
        registerCompareAggregateFingerprints(project, extension)
        project.tasks.register("compareProjectFingerprints", CompareProjectFingerprintsTask::class.java) { task ->
            task.group = "verification"
            task.description = "Explains changes to production inputs by build and project"
            task.current.set(project.tasks.named("aggregateFingerprints", AggregateFingerprintsTask::class.java).flatMap { it.projectManifest })
        }
    }

    private fun registerAggregateFingerprintsTask(project: Project, extension: FingerprintExtension) {
        project.tasks.register("aggregateFingerprints", AggregateFingerprintsTask::class.java) { task ->
            configureAggregateFingerprintsTask(task, project, extension)
        }
    }

    private fun configureAggregateFingerprintsTask(task: AggregateFingerprintsTask, project: Project, extension: FingerprintExtension) {
        val localTask = project.tasks.named("generateFingerprint", FingerprintTask::class.java)
        setLocalTaskDependencies(task, localTask)
        addIncludedBuilds(task, project, extension)
        setAggregateOutputPaths(task, project)
        warnOnOmittedPublicationManifest(task, project)
    }

    private fun warnOnOmittedPublicationManifest(task: AggregateFingerprintsTask, project: Project) {
        val manifestUse = ConventionUse()
        task.publicationManifest.convention(manifestUse.absent(project.providers))
        task.configurationWarnings.set(
            project.provider {
                listOfNotNull(OMITTED_PUBLICATION_MANIFEST.takeIf { manifestUse.usedWhile { task.publicationManifest.isPresent } })
            },
        )
    }

    private fun setLocalTaskDependencies(task: AggregateFingerprintsTask, localTask: org.gradle.api.tasks.TaskProvider<FingerprintTask>) {
        task.localFingerprint.set(localTask.flatMap { it.outputFile })
        task.projectManifests.from(localTask.flatMap { it.projectManifest })
        task.localManifest.set(localTask.flatMap { it.manifestFile })
    }

    private fun setAggregateOutputPaths(task: AggregateFingerprintsTask, project: Project) {
        task.outputFile.set(project.layout.buildDirectory.file("aggregate-fingerprint.txt"))
        task.projectManifest.set(project.layout.buildDirectory.file("project-fingerprints.tsv"))
        task.projectVersion.set(project.version.toString())
        task.targetSelection.convention("default")
        task.outputManifestFile.set(project.layout.buildDirectory.file("aggregate-fingerprint-manifest.log"))
    }

    private fun addIncludedBuilds(task: AggregateFingerprintsTask, project: Project, extension: FingerprintExtension) {
        fun includedFiles(name: String) = extension.includedBuilds.orElse(emptySet()).map { names ->
            names.map { buildName ->
                val build = project.gradle.includedBuild(buildName)
                project.files(build.projectDir.resolve("build/$name")).builtBy(build.task(":generateFingerprint"))
            }
        }
        task.projectManifests.from(includedFiles("local-project-fingerprints.tsv"))
        task.includedFingerprints.from(includedFiles("fingerprint.txt"))
        task.includedManifests.from(includedFiles("fingerprint-manifest.log"))
    }

    private fun registerCompareAggregateFingerprints(project: Project, extension: FingerprintExtension) {
        project.tasks.register("compareAggregateFingerprints", CompareAggregateFingerprintsTask::class.java) { task ->
            val aggregateTask = project.tasks.named("aggregateFingerprints", AggregateFingerprintsTask::class.java)
            task.currentFingerprint.set(aggregateTask.flatMap { it.outputFile })
            task.expectedFingerprint.set(extension.compareToFile)
        }
    }
}

private fun Project.isRoot(): Boolean = this == rootProject

private fun Project.escalateWarnings(extension: FingerprintExtension) {
    val enabled = extension.warningsAsErrors
    tasks.withType(FingerprintTask::class.java).configureEach { it.warningsAsErrors.convention(enabled) }
    tasks.withType(IndexPublicationFiles::class.java).configureEach { it.warningsAsErrors.convention(enabled) }
    tasks.withType(AggregateFingerprintsTask::class.java).configureEach { it.warningsAsErrors.convention(enabled) }
    tasks.withType(PublicationFingerprintsTask::class.java).configureEach { it.warningsAsErrors.convention(enabled) }
}

private class FingerprintInputs(
    val classpath: ConfigurableFileCollection,
    val sources: ConfigurableFileCollection,
    val publishedArtifacts: ConfigurableFileCollection,
)

private fun FingerprintInputs.index(entries: ListProperty<String>) {
    entries.addAll(classpath.indexEntries(InputKind.CLASSPATH))
    entries.addAll(sources.indexEntries(InputKind.SOURCE))
    entries.addAll(publishedArtifacts.indexEntries(InputKind.ARTIFACT))
}

private enum class InputKind { CLASSPATH, SOURCE, ARTIFACT }

internal class FingerprintInputsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.exposePublicationIndex()
        val index = project.tasks.register("indexFingerprintInputs", IndexFingerprintInputs::class.java) { task ->
            task.group = "verification"
            task.description = "Lists local files for the root fingerprint"
            val inputs = FingerprintInputs(project.files(), project.files(), project.files())
            configureProjectFingerprints(inputs, project)
            task.entries.add(project.path)
            inputs.index(task.entries)
            task.output.set(project.layout.buildDirectory.file("fingerprint/inputs.txt"))
        }
        project.configurations.consumable("fingerprintInputsElements") { configuration ->
            configuration.fingerprintVariant(project, "fingerprint-inputs")
            configuration.outgoing.artifact(index.flatMap { it.output })
        }
    }
}

@DisableCachingByDefault(because = "The index contains absolute paths in this checkout")
internal abstract class IndexFingerprintInputs : DefaultTask() {
    @get:Input
    abstract val entries: ListProperty<String>

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun writeIndex() {
        output.get().asFile.writeText(entries.get().joinToString("\n"))
    }
}

private fun ConfigurableFileCollection.indexEntries(kind: InputKind) = elements.map { files ->
    files.map { "${kind.name}|${it.asFile.toURI()}" }
}

internal fun Project.selectedPaths(included: Set<String>) = subprojects.filter { included.isEmpty() || it.name in included }.map { it.path }

internal fun Project.resolveInputs(paths: List<String>, type: String): Configuration {
    val projects = paths.map { dependencies.project(mapOf("path" to it)) }
    return configurations.detachedConfiguration(*projects.toTypedArray()).apply {
        fingerprintVariant(this@resolveInputs, type)
        isTransitive = false
    }
}

internal fun Configuration.fingerprintVariant(project: Project, type: String) {
    attributes.attribute(Category.CATEGORY_ATTRIBUTE, project.objects.named(Category::class.java, Category.VERIFICATION))
    attributes.attribute(VerificationType.VERIFICATION_TYPE_ATTRIBUTE, project.objects.named(VerificationType::class.java, type))
}

private fun configureProjectFingerprints(task: FingerprintInputs, sub: Project) {
    task.addNonTestCompileClasspaths(sub)
    sub.pluginManager.withPlugin("java") { configureJavaProject(task, sub) }
    sub.pluginManager.withPlugin("org.jetbrains.kotlin.jvm") { configureJavaProject(task, sub) }
    sub.pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") { configureKmpProject(task, sub) }
}

private fun configureJavaProject(task: FingerprintInputs, sub: Project) {
    task.addJavaMainSources(sub)
    task.addJavaJarArtifact(sub)
}

private fun configureKmpProject(task: FingerprintInputs, sub: Project) {
    task.addKmpMainSources(sub)
    task.addKmpPublishedArtifacts(sub)
}

private fun Any.invokeNoArg(methodName: String): Any? = javaClass.methods.firstOrNull { it.name == methodName && it.parameterCount == 0 }?.invoke(this)

private fun Any.asIterableOrEmpty(): Iterable<Any> {
    val iterator = (invokeNoArg("iterator") as? Iterator<*>) ?: return emptyList()
    return Iterable { iterator }.filterNotNull()
}

private fun Project.kotlinExtensionOrNull(): Any? = extensions.findByName("kotlin")

private fun Project.kmpSourceSets(): Sequence<Any> {
    val kotlinExt = kotlinExtensionOrNull() ?: return emptySequence()
    val sourceSets = kotlinExt.invokeNoArg("getSourceSets") ?: return emptySequence()
    return sourceSets.asIterableOrEmpty().asSequence()
}

private fun Any.kmpNameOrNull(): String? = invokeNoArg("getName") as? String

private fun Any.kmpKotlinOrNull(): SourceDirectorySet? = invokeNoArg("getKotlin") as? SourceDirectorySet

private fun Any.kmpResourcesOrNull(): SourceDirectorySet? = invokeNoArg("getResources") as? SourceDirectorySet

private fun Project.kmpMainSourceSets(): Sequence<Any> = kmpSourceSets().filter { it.kmpNameOrNull()?.endsWith("Main") == true }

private fun FingerprintInputs.addNonTestCompileClasspaths(from: Project) {
    from.configurations.matching { it.isCompileClasspathConfiguration() }.forEach { cfg -> classpath.from(cfg) }
}

private fun org.gradle.api.artifacts.Configuration.isCompileClasspathConfiguration(): Boolean {
    val name = name.lowercase()
    return isCanBeResolved && (name.contains("compileclasspath") || name.contains("compilationclasspath")) && !name.contains("test")
}

private fun FingerprintInputs.addJavaMainSources(from: Project) {
    val sourceSets = from.extensions.getByType(SourceSetContainer::class.java)
    val main = sourceSets.getByName("main")
    sources.from(main.allSource)
}

private fun FingerprintInputs.addJavaJarArtifact(from: Project) {
    val jarTask = from.tasks.named("jar", Jar::class.java)
    publishedArtifacts.from(jarTask.flatMap { it.archiveFile })
}

private fun FingerprintInputs.addKmpMainSources(from: Project) {
    from.kmpMainSourceSets().forEach { ss ->
        ss.kmpKotlinOrNull()?.let { sources.from(it) }
        ss.kmpResourcesOrNull()?.let { sources.from(it) }
    }
}

private fun FingerprintInputs.addKmpPublishedArtifacts(from: Project) {
    from.configurations.matching { it.isPublishableKmpConfiguration() }.forEach { cfg ->
        publishedArtifacts.from(cfg.outgoing.artifacts.files)
    }
}

private fun org.gradle.api.artifacts.Configuration.isPublishableKmpConfiguration(): Boolean {
    val n = name.lowercase()
    return isCanBeConsumed && (n.endsWith("apielements") || n.endsWith("runtimeelements")) && !n.contains("test")
}
