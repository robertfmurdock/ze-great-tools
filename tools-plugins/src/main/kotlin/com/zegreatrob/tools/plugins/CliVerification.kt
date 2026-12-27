package com.zegreatrob.tools.plugins

import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.bundling.Zip
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest
import java.nio.file.Files

fun Project.configureCliVerification() {
    subprojects {
        tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach { exclude("**/NativeDistributionTest*") }
    }
    tasks.named("check") { dependsOn(provider { (getTasksByName("check", true) - this).toList() }) }
    tasks.register("collectResults") {
        group = "verification"
        description = "Collects test results from CLI modules"
        dependsOn(provider { (getTasksByName("collectResults", true) - this).toList() })
    }
}

private fun Project.configureNativeTests(kotlin: KotlinMultiplatformExtension, target: String) {
    val testHelp = tasks.register<Sync>("nativeTestHelp") {
        from(kotlin.sourceSets.getByName("commonMain").resources) {
            include("help/**")
            includeEmptyDirs = false
            eachFile { path = path.removePrefix("help/") }
        }
        into(layout.buildDirectory.dir("bin/$target/debugTest/help"))
    }
    tasks.withType<KotlinNativeTest>().configureEach {
        inputs.files(testHelp)
        environment("EXPECTED_VERSION", project.version.toString())
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
}

fun Project.configureNativeVerification(
    target: String,
    command: String,
    nativeZip: TaskProvider<Zip>,
    checksum: TaskProvider<out Task>,
) {
    val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
    configureNativeTests(kotlin, target)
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
        inputs.files(tasks.named<Zip>("jvmDistZip"), tasks.named("jvmDistZipChecksum"))
        val jvm = install.map { it.destinationDir.resolve("bin/$command") }
        doFirst {
            systemProperty("nativeCommand", extracted.get().file(command).asFile.absolutePath)
            systemProperty("jvmCommand", jvm.get().absolutePath)
        }
    }
    tasks.named("check") { dependsOn(distributionTest) }
}
