import com.zegreatrob.tools.fingerprint.FingerprintTask
import com.zegreatrob.tools.plugins.CLI_INPUT_SCHEMA
import com.zegreatrob.tools.plugins.NpmCliExtension
import com.zegreatrob.tools.plugins.configureCliVerification
import com.zegreatrob.tools.plugins.configureNativeVerification
import com.zegreatrob.tools.plugins.configureRelativeKlibPaths
import nl.littlerobots.vcu.plugin.versionSelector
import org.gradle.crypto.checksum.Checksum
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins {
    id("com.zegreatrob.tools.dashboard-test-summary")
    id("com.zegreatrob.tools.plugins.yarn-lock")
    base
    alias(libs.plugins.org.gradle.crypto.checksum) apply false
    id("com.zegreatrob.tools.plugins.npm-cli") apply false
    alias(libs.plugins.org.jetbrains.kotlin.multiplatform) apply false
    alias(libs.plugins.nl.littlerobots.version.catalog.update)
    id("com.zegreatrob.tools.fingerprint")
}

group = "com.zegreatrob.tools"

subprojects {
    plugins.withId("com.zegreatrob.tools.plugins.npm-cli") {
        if (name != "work-cards-cli") {
            tasks.withType<Tar>().matching { it.name == "jsCliTar" }.configureEach {
                into("package")
                include("kotlin/**", "package.json", "LICENSE", "README.md")
                filesMatching("kotlin/bin/*") { permissions { unix("755") } }
            }
        }
        registerZipChecksum("jvmDistZip")
        // Each CLI declares its target after Kotlin DSL accessor generation so native selection
        // doesn't change the classpath of the JVM and Node test actions.
        val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
        kotlin.targets.withType<KotlinNativeTarget>().configureEach {
            project.configureNativeCli(this)
        }
    }
    plugins.withId("org.jetbrains.kotlin.multiplatform") {
        configureRelativeKlibPaths()
        dependencies {
            add("commonTestImplementation", platform(libs.testmints.bom))
        }
        extensions.configure<KotlinMultiplatformExtension>("kotlin") {
            @OptIn(ExperimentalKotlinGradlePluginApi::class)
            compilerOptions {
                allWarningsAsErrors = true
            }
        }
    }
}

configureCliVerification()

fingerprintConfig {
    includedProjects = setOf("digger-cli", "tagger-cli", "work-cards-cli")
    publicationProjects.set(emptySet())
    warningsAsErrors.set(true)
}

tasks.aggregateFingerprints {
    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
}

tasks {
    assemble { dependsOn(provider { (getTasksByName("assemble", true) - this).toList() }) }
    clean { dependsOn(provider { (getTasksByName("clean", true) - this).toList() }) }
    register("formatKotlin") {
        group = "formatting"
        description = "Applies Kotlin code formatting across all CLI modules"
        dependsOn(provider { (getTasksByName("formatKotlin", true) - this).toList() })
    }
    register("release") {
        group = "publishing"
        description = "Orchestrates publishing of all CLI modules"
        mustRunAfter(check)
        finalizedBy(provider { (getTasksByName("publish", true)).toList() })
        if (!isSnapshot()) {
            dependsOn(provider { (getTasksByName("publishPlugins", true) - this).toList() })
        }
    }
    generateFingerprint {
        // Publication runs without the opt-in Kotlin/Native targets.
        sources.from(fileTree(projectDir) {
            include("*/src/nativeMain/**", "*/src/linuxX64Main/**")
        })
        publishedArtifacts.from(project(":work-cards-cli").tasks.withType<Tar>().named { it == "jsCliTar" })
        digestInputDumpFile.set(layout.buildDirectory.file("fingerprint-dump.txt"))
    }
}

fun Project.isSnapshot() = version.toString().contains("SNAPSHOT")

versionCatalogUpdate {
    val rejectRegex = "^[0-9.]+[0-9](-RC|-M[0-9]*|-RC[0-9]*.*|-rc[0-9]*|-beta.*|-Beta.*|-alpha.*|-dev.*)$".toRegex()
    versionSelector { versionCandidate ->
        !rejectRegex.matches(versionCandidate.candidate.version)
    }
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
fun Project.configureNativeCli(target: KotlinNativeTarget) {
    val command = name.removeSuffix("-cli")
    val npmCli = extensions.getByType<NpmCliExtension>()
    target.binaries.executable(listOf(NativeBuildType.RELEASE)) {
        baseName = command
        entryPoint = "com.zegreatrob.tools.${command.replace("-", "")}.cli.nativeMain"
    }
    val classifier = target.konanTarget.name.replace('_', '-')
    val archive = registerNativeZip(command, target.binaries.getExecutable("RELEASE").linkTaskProvider, npmCli, classifier)
    val checksum = registerZipChecksum(archive.name)
    configureNativeVerification(target.name, command, archive, checksum)
}

fun Project.registerNativeZip(
    command: String,
    linkTask: TaskProvider<out Task>,
    npmCli: NpmCliExtension,
    classifier: String,
) = tasks.register<Zip>("nativeZip") {
    group = "distribution"
    description = "Package native $command and resources"
    archiveBaseName.set(command)
    archiveClassifier.set(classifier)
    from(linkTask) {
        include("$command.kexe")
        rename { command }
        filePermissions { unix("755") }
    }
    from("src/commonMain/resources")
    if (npmCli.guideResourcesDir.isPresent) from(npmCli.guideResourcesDir)
}

// Checksum owns a directory, whereas each Zip owns one file in distributions.
fun Project.registerZipChecksum(archiveTask: String) = tasks.register<Checksum>("${archiveTask}Checksum") {
    group = "distribution"
    description = "Generate SHA-256 for $archiveTask"
    inputFiles.from(tasks.named<Zip>(archiveTask))
    outputDirectory.set(layout.buildDirectory.dir("cli-checksums/$archiveTask"))
    checksumAlgorithm.set(Checksum.Algorithm.SHA256)
    appendFileNameToChecksum.set(false)
}

if (providers.gradleProperty("nativeCli").orNull == "linuxX64") {
    val repo = rootDir.parentFile
    val gradleVersion = gradle.gradleVersion
    val kotlinVersion = libs.versions.kotlin
    val javaVersion = providers.systemProperty("java.runtime.version")
    val shared = fileTree(repo) {
        include("LICENSE", "gradle/wrapper/gradle-wrapper.properties")
        include("command-line-tools/kotlin-js-store/yarn.lock")
        include("command-line-tools/build.gradle.kts", "command-line-tools/gradle.properties", "command-line-tools/LICENSE")
        include("tools-plugins/src/main/**/plugins/NpmCliPlugin.kt", "tools-plugins/src/main/**/plugins/CopyPackageFile.kt")
        include("tools-plugins/src/main/**/plugins/NativeCli.kt", "tools-plugins/src/main/**/plugins/KlibPaths.kt")
        include("tools-plugins/src/main/**/plugins/mp.gradle.kts")
    }
    val commands = subprojects.associate { module ->
        val command = module.name.removeSuffix("-cli")
        val suffix = module.name.split("-").joinToString("") { it.replaceFirstChar(Char::uppercase) }
        val fingerprint = tasks.register<FingerprintTask>("fingerprint$suffix") {
            mustRunAfter("kotlinStoreYarnLock")
            buildName.set(command)
            pluginVersion.set(CLI_INPUT_SCHEMA)
            baseDir.set(repo)
            sources.from(shared, module.mainInputs(), module.file("README.md"))
            namedValues.put("gradle", gradleVersion)
            namedValues.put("kotlin", kotlinVersion)
            namedValues.put("java", javaVersion)
            val graphs = listOf("jvmRuntimeClasspath", "jsRuntimeClasspath", "linuxX64CompileKlibraries").map { path ->
                val graph = module.configurations.getByName(path).incoming
                namedClasspath(path, graph.artifactView { componentFilter { it is ModuleComponentIdentifier } }.files)
                graph
            }
            sources.from(providers.provider {
                graphs.flatMap { it.resolutionResult.allComponents }.mapNotNull { component ->
                    val id = component.id as? ProjectComponentIdentifier
                    id?.projectName?.takeUnless { it == module.name }
                }.distinct().map { name ->
                    val directory = repo.resolve("tools/$name")
                    require(directory.resolve("build.gradle.kts").isFile) { "Unknown CLI dependency $name" }
                    mainInputs(directory)
                }
            })
            // The digest includes repository paths even for files from separate file trees.
            inputs.property("sourcePaths", sources.elements.map { files -> files.map { it.asFile.relativeTo(repo).path }.sorted() })
            outputFile.set(layout.buildDirectory.file("cli/$command/hash"))
            manifestFile.set(layout.buildDirectory.file("cli/$command/manifest.log"))
            projectManifest.set(layout.buildDirectory.file("cli/$command/projects.tsv"))
        }
        command to fingerprint.flatMap { it.outputFile }
    }
    tasks.register("cliReleaseInputs") {
        group = "publishing"
        description = "Collect command fingerprints before version substitution"
        val output = layout.buildDirectory.file("cli-inputs.tsv")
        val candidate = version.toString()
        inputs.property("candidate", candidate)
        inputs.files(commands.values)
        outputs.file(output)
        doLast {
            output.get().asFile.printWriter().use { writer ->
                writer.println("$CLI_INPUT_SCHEMA\t$candidate")
                commands.forEach { (command, hash) ->
                    writer.println("$command\t${hash.get().asFile.readText()}")
                }
            }
        }
    }
}

fun Project.mainInputs(directory: File = projectDir) = fileTree(directory) {
    include("build.gradle.kts", "src/*Main/**", "src/nativeInterop/**")
    exclude("src/macos*Main/**")
}
