package com.zegreatrob.tools.plugins

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.bundling.Compression
import org.gradle.api.tasks.bundling.Tar
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.process.CommandLineArgumentProvider
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl
import org.jetbrains.kotlin.gradle.targets.js.npm.npmProject

val Project.cliCommand: String get() = name.removeSuffix("-cli")
val Project.cliPackage: String get() = "com.zegreatrob.tools.${cliCommand.replace("-", "")}.cli"

fun Project.includeCliGuide() {
    val root = rootProject.file("../tools/$cliCommand-guide/src/commonMain/resources")
    val guide = root.resolve("help/$cliCommand-guide.md")
    val resources = extensions.getByType(KotlinMultiplatformExtension::class.java).sourceSets.getByName("commonMain").resources
    resources.srcDir(root)
    resources.exclude { !it.isDirectory && it.file.startsWith(root) && it.file != guide }
}

private const val HOMEPAGE = "https://github.com/robertfmurdock/ze-great-tools"

abstract class NpmCliExtension {
    abstract val packageName: Property<String>
    abstract val description: Property<String>
    abstract val keywords: ListProperty<String>
    abstract val repositoryUrl: Property<String>
    abstract val files: ListProperty<String>

    init {
        repositoryUrl.convention("$HOMEPAGE.git")
        files.convention(listOf("kotlin", "README.md", "LICENSE"))
    }
}

class NpmCliPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val npmCli = project.extensions.create<NpmCliExtension>("npmCli")
        val command = project.cliCommand
        val directory = project.projectDir.relativeTo(project.rootDir.parentFile).invariantSeparatorsPath
        npmCli.packageName.convention("@continuous-excellence/$command")
        project.pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            val kotlin = project.extensions.getByType<KotlinMultiplatformExtension>()
            val mainNpmProjectDir = project.objects.directoryProperty()
            kotlin.targets.withType<KotlinJsTargetDsl>().named { it == "js" }.configureEach {
                val mainCompilation = compilations.getByName("main")
                mainNpmProjectDir.set(project.provider { mainCompilation.npmProject }.flatMap { it.dir })
                project.configureLocalSourceMaps(mainNpmProjectDir)
                mainCompilation.packageJson {
                    name = npmCli.packageName.get()
                    customField("package-name", name)
                    npmCli.description.orNull?.let { customField("description", it) }
                    customField("author", "rob@continuousexcellence.io")
                    customField("license", "MIT")
                    customField("keywords", npmCli.keywords.get().toTypedArray())
                    customField("bin", mapOf(command to "kotlin/bin/$command"))
                    customField("homepage", HOMEPAGE)
                    customField(
                        "repository",
                        mapOf("type" to "git", "url" to npmCli.repositoryUrl.get(), "directory" to directory),
                    )
                    customField("bugs", mapOf("url" to "$HOMEPAGE/issues"))
                    customField("engines", mapOf("node" to ">=23.0.0"))
                    customField("files", npmCli.files.get().toTypedArray())
                }
            }

            project.tasks.withType<ProcessResources>().named { it == "jsProcessResources" }.configureEach {
                val launcher = "bin/$command"
                inputs.property("executableLauncher", launcher)
                filesMatching(launcher) { permissions { unix("755") } }
            }

            val packageJson by lazy { project.tasks.named("jsPackageJson") }
            val executableSync by lazy { project.tasks.named("jsProductionExecutableCompileSync") }
            val npmInstall by lazy { project.rootProject.tasks.named("kotlinNpmInstall") }
            val rootLicense = project.rootProject.layout.projectDirectory.file("LICENSE")
            val parentLicense = project.rootProject.layout.projectDirectory.file("../LICENSE")
            val licenseFile = if (rootLicense.asFile.exists()) rootLicense else parentLicense

            val readme = project.layout.projectDirectory.file("README.md")
            val docs = listOf(licenseFile.asFile, readme.asFile)

            val jsCliTar = project.tasks.register<Tar>("jsCliTar") {
                group = "distribution"
                description = "Packages the JavaScript CLI for npm"
                dependsOn(npmInstall)
                into("package")
                from(docs, packageJson)
                from(executableSync) {
                    into("kotlin")
                    val files = npmCli.files.get()
                    if ("kotlin" !in files) {
                        include(files.filter { it.startsWith("kotlin/") }.map { it.removePrefix("kotlin/") })
                    }
                    filesMatching("bin/*") { permissions { unix("755") } }
                }
                compression = Compression.GZIP
                archiveFileName.convention("${project.name}-js.tgz")
            }

            project.tasks.register<Exec>("jsLink") {
                group = "build setup"
                description = "Link CLI to local npm for development testing"
                dependsOn(npmInstall)
                inputs.files(docs, packageJson, executableSync)
                workingDir(mainNpmProjectDir)
                commandLine("npm", "link")
                doFirst {
                    docs.forEach { it.copyTo(workingDir.resolve(it.name), overwrite = true) }
                }
            }

            val isSnapshot = project.provider { project.isSnapshot() }
            val jsPublish = project.tasks.register<Exec>("jsPublish") {
                group = "publishing"
                description = "Publishes the JavaScript CLI to npm"
                val archive = jsCliTar.flatMap { it.archiveFile }
                inputs.file(archive).withPathSensitivity(PathSensitivity.NONE)
                mustRunAfter(project.tasks.named("check"))
                workingDir(mainNpmProjectDir)
                executable = "npm"
                val options = isSnapshot.map { snapshot ->
                    if (snapshot) {
                        listOf("--dry-run", "--access", "public", "--tag", "snapshot")
                    } else {
                        listOf("--access", "public", "--provenance")
                    }
                }
                argumentProviders.add(CommandLineArgumentProvider { listOf("publish", archive.get().asFile.absolutePath) + options.get() })
            }

            project.tasks.register("publish") {
                group = "publishing"
                description = "Publish CLI to npm registry"
                dependsOn(jsPublish)
                mustRunAfter(project.tasks.named("check"))
            }
        }
    }

    private fun Project.isSnapshot() = version.toString().contains("SNAPSHOT")
}
