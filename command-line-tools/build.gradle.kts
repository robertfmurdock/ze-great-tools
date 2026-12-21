import com.zegreatrob.tools.fingerprint.FingerprintTask
import com.zegreatrob.tools.plugins.NpmCliExtension
import com.zegreatrob.tools.plugins.configureRelativeKlibPaths
import com.zegreatrob.tools.plugins.nativeCliTarget
import nl.littlerobots.vcu.plugin.versionSelector
import org.gradle.crypto.checksum.Checksum
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest
import java.nio.file.Files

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
        configureNativeCli()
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

fingerprintConfig {
    includedProjects = setOf("digger-cli", "tagger-cli", "work-cards-cli")
}

tasks {
    assemble { dependsOn(provider { (getTasksByName("assemble", true) - this).toList() }) }
    check { dependsOn(provider { (getTasksByName("check", true) - this).toList() }) }
    clean { dependsOn(provider { (getTasksByName("clean", true) - this).toList() }) }
    register("collectResults") {
        group = "verification"
        description = "Collects test results from CLI modules"
        dependsOn(provider { (getTasksByName("collectResults", true) - this).toList() })
    }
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
fun Project.configureNativeCli() {
    tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach { exclude("**/NativeDistributionTest*") }

    val target = nativeCliTarget() ?: return
    val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
    val command = name.removeSuffix("-cli")
    val npmCli = extensions.getByType<NpmCliExtension>()
    target.binaries.executable(listOf(NativeBuildType.RELEASE)) {
        baseName = command
        entryPoint = "com.zegreatrob.tools.${command.replace("-", "")}.cli.nativeMain"
    }
    configureNativeTests(npmCli, target.name)
    val classifier = target.konanTarget.name.replace('_', '-')
    val archive = registerNativeZip(command, target.binaries.getExecutable("RELEASE").linkTaskProvider, npmCli, classifier)
    registerNativeDistributionTest(command, archive, kotlin)
}

fun Project.configureNativeTests(npmCli: NpmCliExtension, target: String) {
    val testHelp = tasks.register<Sync>("nativeTestHelp") {
        from("src/commonMain/resources/help")
        if (npmCli.guideResourcesDir.isPresent) from(npmCli.guideResourcesDir.dir("help"))
        into(layout.buildDirectory.dir("bin/$target/debugTest/help"))
    }
    tasks.withType<KotlinNativeTest>().configureEach {
        if (npmCli.guideResourcesDir.isPresent) inputs.files(testHelp)
        environment("EXPECTED_VERSION", project.version.toString())
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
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

fun Project.registerNativeDistributionTest(
    command: String,
    nativeZip: TaskProvider<Zip>,
    kotlin: KotlinMultiplatformExtension,
) {
    val checksum = registerZipChecksum(nativeZip.name)
    val extracted = layout.buildDirectory.dir("installed native é")
    val extractNative = tasks.register<Sync>("extractNative") {
        from(zipTree(nativeZip.flatMap { it.archiveFile }))
        into(extracted)
        // Replacing a signed executable in place can leave macOS using its previous signature.
        doFirst {
            Files.deleteIfExists(extracted.get().file(command).asFile.toPath())
        }
    }
    val distributionTest = tasks.register<Test>("nativeDistributionTest") {
        group = "verification"
        description = "Compare extracted native $command with the installed JVM command"
        useJUnitPlatform()
        environment("EXPECTED_VERSION", project.version)
        val suite = kotlin.jvm().compilations.getByName("test")
        testClassesDirs = suite.output.classesDirs
        classpath = suite.output.allOutputs + suite.runtimeDependencyFiles
        include("**/NativeDistributionTest.class")
        val install = tasks.named<Sync>("installJvmDist")
        inputs.files(nativeZip, checksum, extractNative, install)
        inputs.files(tasks.named<Zip>("jvmDistZip"), tasks.named<Checksum>("jvmDistZipChecksum"))
        val jvm = install.map { it.destinationDir.resolve("bin/$command") }
        doFirst {
            systemProperty("nativeCommand", extracted.get().file(command).asFile.absolutePath)
            systemProperty("jvmCommand", jvm.get().absolutePath)
        }
    }
    tasks.named("check") { dependsOn(distributionTest) }
}

if (providers.gradleProperty("nativeCli").orNull == "linuxX64") {
    val schema = "cli-inputs-v2"
    val repo = rootDir.parentFile
    val toolchain = tasks.register<WriteProperties>("cliToolchain") {
        destinationFile.set(layout.buildDirectory.file("cli/toolchain.properties"))
        property("gradle", gradle.gradleVersion)
        property("kotlin", libs.versions.kotlin.get())
        property("java", System.getProperty("java.runtime.version"))
    }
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
        val runtime by lazy {
            listOf("jvmRuntimeClasspath", "jsRuntimeClasspath", "linuxX64CompileKlibraries")
                .associateWith { module.configurations.getByName(it).incoming }
        }
        // Separate target directories preserve membership and names even for identical artifacts.
        val dependencies = tasks.register<Sync>("stage${suffix}Dependencies") {
            into(layout.buildDirectory.dir("cli/$command/dependencies"))
            runtime.forEach { (path, graph) ->
                from(graph.artifactView { componentFilter { it is ModuleComponentIdentifier } }.files) { into(path) }
            }
        }
        val fingerprint = tasks.register<FingerprintTask>("fingerprint$suffix") {
            buildName.set(command)
            pluginVersion.set(schema)
            baseDir.set(repo)
            sources.from(shared, toolchain, files(dependencies).asFileTree, module.mainInputs(), module.file("README.md"))
            val graphs = runtime.values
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
    val cliInputs = tasks.register("cliReleaseInputs") {
        group = "publishing"
        description = "Collect command fingerprints before version substitution"
        val output = layout.buildDirectory.file("cli-inputs.tsv")
        val candidate = version.toString()
        inputs.property("candidate", candidate)
        inputs.files(commands.values)
        outputs.file(output)
        doLast {
            output.get().asFile.printWriter().use { writer ->
                writer.println("$schema\t$candidate")
                commands.forEach { (command, hash) ->
                    writer.println("$command\t${hash.get().asFile.readText()}")
                }
            }
        }
    }
    tasks.check { dependsOn(cliInputs) }
}

fun Project.mainInputs(directory: File = projectDir) = fileTree(directory) {
    include("build.gradle.kts", "src/*Main/**", "src/nativeInterop/**")
    exclude("src/macos*Main/**")
}
