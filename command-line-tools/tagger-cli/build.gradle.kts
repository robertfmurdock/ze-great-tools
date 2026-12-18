@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.apache.tools.ant.filters.ReplaceTokens
import org.gradle.crypto.checksum.Checksum
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.targets.js.npm.npmProject

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
    id("com.zegreatrob.tools.plugins.lint")
    alias(libs.plugins.io.sdkman.vendors)
    alias(libs.plugins.org.gradle.crypto.checksum)
    id("com.zegreatrob.tools.plugins.npm-cli")
}

tasks.register<Checksum>("jvmDistZipChecksum") {
    group = "distribution"
    description = "Generate SHA-256 checksum for JVM distribution zip"
    inputFiles.from(tasks.named("jvmDistZip"))
    outputDirectory.set(layout.buildDirectory.dir("distributions"))
    checksumAlgorithm.set(Checksum.Algorithm.SHA256)
    appendFileNameToChecksum.set(false)
}

val generatedDirectory = project.layout.buildDirectory.dir("generated-sources/templates/kotlin/main")

npmCli {
    packageName.set("@continuous-excellence/tagger")
    description.set("Deterministic semantic versioning from git history. Platform-neutral CLI for calculating versions based on commit messages, with zero configuration required.")
    binaryName.set("tagger")
    directory.set("command-line-tools/tagger-cli")
    guideResourcesDir.set(rootProject.layout.projectDirectory.dir("../tools/tagger-guide/src/commonMain/resources"))
    guideFile.set("help/tagger-guide.md")
    keywords.set(
        listOf(
            "semantic-versioning",
            "semver",
            "git-tags",
            "release-automation",
            "version-management",
            "gradle-plugin",
            "ci-cd",
            "devops",
            "git",
            "contribution",
            "pair",
            "agile",
            "coaching",
            "statistics",
        ),
    )
}

kotlin {
    jvmToolchain(21)
    jvm {
        binaries {
            executable {
                mainClass.set("com.zegreatrob.tools.tagger.cli.MainKt")
            }
        }
    }
    js {
        nodejs {
            useCommonJs()
            binaries.executable()
            testTask {
                useMocha { timeout = "10s" }
                environment("EXPECTED_VERSION", "${project.version}")
                environment("GIT_CONFIG_GLOBAL", "/dev/null")
                environment("GIT_CONFIG_SYSTEM", "/dev/null")
                environment("GIT_CONFIG_COUNT", "0")
                environment("GIT_CONFIG_PARAMETERS", "")
            }
        }
    }
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    compilerOptions {
        optIn.add("com.zegreatrob.tools.InternalToolsApi")
        allWarningsAsErrors = true
    }
}

dependencies {
    commonMainImplementation(platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
    commonMainImplementation("com.zegreatrob.tools:cli-tools")
    commonMainImplementation("com.zegreatrob.tools:tagger-json")
    commonMainImplementation("com.zegreatrob.tools:tagger-core")
    commonMainImplementation("com.zegreatrob.tools:tagger-guide")
    commonMainImplementation(libs.com.github.ajalt.clikt.clikt)
    commonMainImplementation(libs.com.github.ajalt.clikt.clikt.markdown)
    commonMainImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json")
    commonTestImplementation("com.zegreatrob.tools:tagger-test")
    commonTestImplementation(kotlin("test"))
    commonTestImplementation(libs.testmints.minassert)
    commonTestImplementation(libs.testmints.standard)
}

tasks {
    withType(Test::class) {
        useJUnitPlatform()
        environment("EXPECTED_VERSION", project.version)
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
    withType<CreateStartScripts> {
        applicationName = "tagger"
    }
    val confirmJsTaggerCanRun = register<Exec>("confirmJsTaggerCanRun") {
        group = "verification"
        description = "Checks that the JavaScript Tagger CLI runs"
        dependsOn("jsCliTar")
        workingDir(kotlin.js().compilations.getByName("main").npmProject.dir)
        commandLine("kotlin/bin/tagger", "calculate-version")
    }
    val confirmJvmTaggerCanRun = register<Exec>("confirmJvmTaggerCanRun") {
        group = "verification"
        description = "Checks that the installed JVM Tagger CLI runs"
        inputs.files(project.tasks.named("installJvmDist"))
        workingDir(layout.projectDirectory)
        commandLine("build/install/tagger-cli-jvm/bin/tagger", "--version")
    }
    check {
        dependsOn(confirmJsTaggerCanRun)
        dependsOn(confirmJvmTaggerCanRun)
    }
    val copyTemplates = register<Copy>("copyTemplates") {
        group = "build"
        description = "Generates Tagger source files from versioned templates"
        inputs.property("version", rootProject.version)
        filteringCharset = "UTF-8"
        from(project.projectDir.resolve("src/commonMain/templates")) {
            filter<ReplaceTokens>("tokens" to mapOf("TAGGER_VERSION" to rootProject.version))
        }
        into(generatedDirectory)
    }
    kotlin.sourceSets {
        commonMain {
            kotlin.srcDir(copyTemplates)
        }
    }
}

tasks.named<Test>("jvmTest") { exclude("**/NativeDistributionTest*") }

if (providers.gradleProperty("nativeCli").isPresent) {
    val target = kotlin.macosArm64 {
        binaries.executable(listOf(org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType.RELEASE)) {
            baseName = "tagger"
            entryPoint = "com.zegreatrob.tools.tagger.cli.nativeMain"
        }
    }
    val testHelp = tasks.register<Copy>("nativeTestHelp") {
        from("src/commonMain/resources/help", npmCli.guideResourcesDir.dir("help"))
        into(layout.buildDirectory.dir("bin/macosArm64/debugTest/help"))
    }
    tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest>().configureEach {
        inputs.files(testHelp)
        environment("EXPECTED_VERSION", project.version.toString())
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
    val binary = target.binaries.getExecutable("RELEASE")
    val nativeZip = tasks.register<Zip>("nativeZip") {
        group = "distribution"
        description = "Package macOS ARM64 Tagger with its help files"
        archiveBaseName.set("tagger")
        archiveClassifier.set("macos-arm64")
        from(binary.linkTaskProvider) {
            include("tagger.kexe")
            rename { "tagger" }
            filePermissions { unix("755") }
        }
        from("src/commonMain/resources")
        from(npmCli.guideResourcesDir)
    }
    val checksum = tasks.register<Checksum>("nativeZipChecksum") {
        group = "distribution"
        description = "Generate SHA-256 for the macOS ARM64 download"
        inputFiles.from(nativeZip)
        outputDirectory.set(layout.buildDirectory.dir("checksums"))
        checksumAlgorithm.set(Checksum.Algorithm.SHA256)
        appendFileNameToChecksum.set(false)
    }
    val extracted = layout.buildDirectory.dir("installed native é")
    val extractNative = tasks.register<Sync>("extractNative") {
        from(zipTree(nativeZip.flatMap { it.archiveFile }))
        into(extracted)
    }
    tasks.register<Test>("nativeDistributionTest") {
        group = "verification"
        description = "Compare extracted native Tagger with the installed JVM command"
        val suite = kotlin.jvm().compilations.getByName("test")
        testClassesDirs = suite.output.classesDirs
        classpath = suite.output.allOutputs + suite.runtimeDependencyFiles
        include("**/NativeDistributionTest.class")
        inputs.files(nativeZip, checksum, extractNative, tasks.named("installJvmDist"))
        doFirst { systemProperty("nativeCommand", extracted.get().file("tagger").asFile.absolutePath) }
    }
}
