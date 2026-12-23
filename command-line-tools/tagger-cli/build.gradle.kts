@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import com.zegreatrob.tools.plugins.nativeCliTarget
import org.apache.tools.ant.filters.ReplaceTokens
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
    project.nativeCliTarget()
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
    "jvmTestImplementation"("com.zegreatrob.tools:native-cli-test")
    "jvmTestImplementation"(libs.org.yaml.snakeyaml)
    commonTestImplementation("com.zegreatrob.tools:tagger-test")
    commonTestImplementation(kotlin("test"))
    commonTestImplementation(libs.testmints.minassert)
    commonTestImplementation(libs.testmints.standard)
}

tasks {
    val packageFile = project.files(withType<Tar>().named { it == "jsCliTar" })
    named<Test>("jvmTest") {
        inputs.files(packageFile).withPathSensitivity(PathSensitivity.NONE)
        doFirst { systemProperty("taggerPackage", packageFile.singleFile.absolutePath) }
    }
    withType(Test::class) {
        inputs.file(layout.projectDirectory.file("../../action.yml")).withPathSensitivity(PathSensitivity.NONE)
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
        commandLine("kotlin/bin/tagger", "calculate-version", "--provenance=disabled")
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
