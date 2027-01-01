package com.zegreatrob.tools.plugins

import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.PathSensitivity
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
import java.io.File
import java.nio.file.Files

fun Project.configureCliVerification() {
    subprojects {
        tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach { exclude("**/NativeDistributionTest*") }
    }
    tasks.named("check") {
        dependsOn(provider { (getTasksByName("check", true) - this).toList() })
        // jsPublish uses npm --dry-run only for snapshot packages.
        dependsOn(
            provider {
                subprojects.filter { it.version.toString().contains("SNAPSHOT") }.map { it.tasks.named("jsPublish") }
            },
        )
    }
    tasks.register("collectResults") {
        group = "verification"
        description = "Collects test results from CLI modules"
        dependsOn(provider { (getTasksByName("collectResults", true) - this).toList() })
    }
}

private fun Project.configureNativeTests(kotlin: KotlinMultiplatformExtension, target: String, expectedVersion: String) {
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
        environment("EXPECTED_VERSION", expectedVersion)
        inputs.property("expectedVersion", expectedVersion)
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
}

fun Project.plannedCliVerification(checkout: File): File? = if (plannedPublication(checkout)?.checking == true) {
    checkout.resolve("build/planned")
} else {
    null
}

fun Project.configureNativeVerification(
    target: String,
    command: String,
    nativeZip: TaskProvider<Zip>,
    checksum: TaskProvider<out Task>,
    planned: File?,
) {
    val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
    val candidate = version.toString()
    val origin = planned?.let {
        val plan = readCliPlan(candidate, it.resolve(CLI_RECORD).readText())
        require(!plan.legacy) { "Expected current CLI plan" }
        plan.commands.getValue(command).origin
    } ?: candidate
    val retained = if (planned != null && origin != candidate) {
        retainedPackages(command, origin, planned.resolve("cli-checksums"))
    } else {
        null
    }
    configureNativeTests(kotlin, target, if (command == "work-cards") origin else candidate)
    val extracted = layout.buildDirectory.dir("installed native é")
    val extractNative = tasks.register<Sync>("extractNative") {
        from(zipTree(retained?.native ?: nativeZip.flatMap { it.archiveFile }))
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
        val packages = retained ?: localPackages(command, nativeZip, checksum)
        systemProperty("packageVersion", origin)
        inputs.property("target", target)
        val suite = kotlin.jvm().compilations.getByName("test")
        testClassesDirs = suite.output.classesDirs
        classpath = suite.output.allOutputs + suite.runtimeDependencyFiles
        include("**/NativeDistributionTest.class")
        inputs.files(extractNative, packages.install, packages.native, packages.jvm, packages.checksums)
            .withPathSensitivity(PathSensitivity.RELATIVE)
        doFirst {
            systemProperty("nativeCommand", extracted.get().file(command).asFile.absolutePath)
            systemProperty("jvmCommand", packages.launcher.get().absolutePath)
            systemProperty("nativeArchive", packages.native.get().asFile.absolutePath)
            systemProperty("jvmArchive", packages.jvm.get().asFile.absolutePath)
            systemProperty("nativeChecksum", packages.nativeChecksum.get().absolutePath)
            systemProperty("jvmChecksum", packages.jvmChecksum.get().absolutePath)
        }
    }
    tasks.named("check") { dependsOn(distributionTest) }
}

private class Packages(
    val native: Provider<RegularFile>,
    val jvm: Provider<RegularFile>,
    val install: Provider<File>,
    val launcher: Provider<File>,
    val nativeChecksum: Provider<File>,
    val jvmChecksum: Provider<File>,
) {
    val checksums = listOf(nativeChecksum, jvmChecksum)
}

private fun Project.localPackages(command: String, nativeZip: TaskProvider<Zip>, checksum: TaskProvider<out Task>): Packages {
    val install = tasks.named<Sync>("installJvmDist")
    val jvmZip = tasks.named<Zip>("jvmDistZip").flatMap { it.archiveFile }
    fun sidecar(task: TaskProvider<out Task>, zip: Provider<RegularFile>) = task.map { it.outputs.files.singleFile }.zip(zip) { directory, archive ->
        directory.resolve(archive.asFile.name + ".sha256")
    }
    return Packages(
        nativeZip.flatMap { it.archiveFile },
        jvmZip,
        install.map { it.destinationDir },
        install.map { it.destinationDir.resolve("bin/$command") },
        sidecar(checksum, nativeZip.flatMap { it.archiveFile }),
        sidecar(tasks.named("jvmDistZipChecksum"), jvmZip),
    )
}

private fun Project.retainedPackages(command: String, origin: String, checksums: File): Packages {
    val assets = CliAssets(command, origin)
    val download = tasks.register<DownloadCliArchives>("downloadCliArchives") {
        group = "verification"
        description = "Fetch the verified JVM and Linux packages for $command at $origin"
        version.set(origin)
        nativeChecksum.set(checksums.resolve(assets.linux + ".sha256"))
        jvmChecksum.set(checksums.resolve(assets.jvm + ".sha256"))
        nativeArchive.set(layout.buildDirectory.file("retained/" + assets.linux))
        jvmArchive.set(layout.buildDirectory.file("retained/" + assets.jvm))
    }

    // A build cache hit skips the download action. Check restored bytes before opening either ZIP.
    fun verified(archive: Provider<RegularFile>) = archive.map { zip ->
        val proof = checksums.resolve(zip.asFile.name + ".sha256")
        require(proof.isFile && proof.readText().trim() == zip.asFile.digest()) { "Wrong digest for ${zip.asFile.name}" }
        zip
    }
    val jvm = verified(download.flatMap { it.jvmArchive })
    val install = tasks.register<Sync>("extractRetainedJvm") {
        from(zipTree(jvm))
        into(layout.buildDirectory.dir("retained-jvm"))
    }
    return Packages(
        verified(download.flatMap { it.nativeArchive }),
        jvm,
        install.map { it.destinationDir },
        install.map { it.destinationDir.resolve(assets.jvm.removeSuffix(".zip") + "/bin/$command") },
        download.flatMap { it.nativeChecksum }.map { it.asFile },
        download.flatMap { it.jvmChecksum }.map { it.asFile },
    )
}
