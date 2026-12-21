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
import java.security.MessageDigest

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
    val cliInputs = tasks.register("cliReleaseInputs") {
        group = "publishing"
        description = "Fingerprint each command's runtime and packaging inputs before version substitution"
        val repo = rootDir.parentFile
        val shared = fileTree(repo) {
            include("LICENSE", "gradle/wrapper/gradle-wrapper.properties")
            include("command-line-tools/kotlin-js-store/yarn.lock")
            include("command-line-tools/build.gradle.kts", "command-line-tools/gradle.properties", "command-line-tools/LICENSE")
            include("tools-plugins/src/main/**/plugins/NpmCliPlugin.kt", "tools-plugins/src/main/**/plugins/CopyPackageFile.kt")
            include("tools-plugins/src/main/**/plugins/NativeCli.kt", "tools-plugins/src/main/**/plugins/KlibPaths.kt")
            include("tools-plugins/src/main/**/plugins/mp.gradle.kts")
        }
        val output = layout.buildDirectory.file("cli-inputs.tsv")
        val candidate = version.toString()
        val toolchain = listOf(gradle.gradleVersion, libs.versions.kotlin.get(), System.getProperty("java.runtime.version"))
        val commands = subprojects.associate { module ->
            val command = module.name.removeSuffix("-cli")
            val paths = listOf("jvmRuntimeClasspath", "jsRuntimeClasspath", "linuxX64CompileKlibraries")
            val runtime = paths.map { module.configurations.getByName(it).incoming }
            val dependencies = runtime.map { graph ->
                graph.artifactView { componentFilter { it is org.gradle.api.artifacts.component.ModuleComponentIdentifier } }.files
            }
            val sources = files(shared, module.fileTree(".") {
                include("build.gradle.kts", "README.md", "src/*Main/**", "src/nativeInterop/**")
                exclude("src/macos*Main/**")
            })
            runtime.forEach { graph ->
                sources.from(providers.provider {
                    graph.resolutionResult.allComponents.mapNotNull { component ->
                        val id = component.id as? org.gradle.api.artifacts.component.ProjectComponentIdentifier
                        if (id == null || id.projectName == module.name) null else {
                            val directory = repo.resolve("tools/${id.projectName}")
                            require(directory.resolve("build.gradle.kts").isFile) { "Unknown CLI dependency $id" }
                            fileTree(directory) {
                                include("build.gradle.kts", "src/*Main/**", "src/nativeInterop/**")
                                exclude("src/macos*Main/**")
                            }
                        }
                    }
                })
            }
            inputs.files(sources, dependencies)
            command to (sources to dependencies)
        }
        outputs.file(output)
        outputs.upToDateWhen { false }
        doLast {
            output.get().asFile.printWriter().use { writer ->
                writer.println("cli-inputs-v1\t$candidate")
                commands.forEach { (command, inputs) ->
                    val (sources, dependencies) = inputs
                    val digest = MessageDigest.getInstance("SHA-256")
                    fun add(value: String) = digest.update("$value\u0000".toByteArray())
                    fun hash(file: File) = digest.update(MessageDigest.getInstance("SHA-256").digest(file.readBytes()))
                    toolchain.forEach(::add)
                    sources.files.sortedBy { it.path }.forEach { add(it.relativeTo(repo).path); hash(it) }
                    dependencies.forEachIndexed { index, files ->
                        add(index.toString())
                        files.files.sortedBy { it.name }.forEach { add(it.name); hash(it) }
                    }
                    writer.println("$command\t${digest.digest().toHexString()}")
                }
            }
        }
    }
    tasks.check { dependsOn(cliInputs) }
}
