package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.gradle.testfixtures.ProjectBuilder
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class CliVerificationTest {
    @TempDir lateinit var directory: File

    @Test
    fun checkSelectsNpmDryRunsWithoutPublishingStablePackages() = setup(object {
        val root = ProjectBuilder.builder().withProjectDir(directory).build()
        val check = root.tasks.register("check")
        val snapshot = ProjectBuilder.builder().withParent(root).withName("snapshot-cli").build()
        val stable = ProjectBuilder.builder().withParent(root).withName("stable-cli").build()
    }) {
        root.configureCliVerification()
        snapshot.version = "1.2.3-SNAPSHOT"
        stable.version = "1.2.3"
        listOf(snapshot, stable).forEach {
            it.tasks.register("check")
            it.tasks.register("jsPublish")
        }
    } exercise {
        check.get().let { task -> task.taskDependencies.getDependencies(task).map { it.path }.toSet() }
    } verify { selected ->
        assertEquals(setOf(":snapshot-cli:check", ":stable-cli:check", ":snapshot-cli:jsPublish"), selected)
    }

    @Test
    fun onlyChangedCommandsLinkButEveryPackageStillRunsThroughVerification() = setup(object {
        val commands = setOf("tagger", "digger", "work-cards")
        val original = commands.associateWith { "a".repeat(64) }
        val previous = cliPlan("1.0.0", original, null)
        val planned = directory.resolve("build/planned").apply { mkdirs() }
        val build = verificationBuild(commands)

        fun graph(changed: Set<String>): Graph {
            val inputs = original.mapValues { (command, hash) -> if (command in changed) "b".repeat(64) else hash }
            val plan = cliPlan("2.0.0", inputs, previous)
            planned.resolve(CLI_RECORD).writeText(plan.record())
            val output = build.withArguments("checkRelease", "-Pversion=2.0.0", "--dry-run", "--offline").build().output
            fun selecting(task: String) = commands.filterTo(mutableSetOf()) { ":$it-cli:$task SKIPPED" in output }
            return Graph(selecting("linkReleaseExecutableLinuxX64"), selecting("nativeDistributionTest"), selecting("extractNative"))
        }
    }) exercise {
        listOf(graph(commands), graph(setOf("digger")), graph(emptySet()))
    } verify { graphs ->
        assertEquals(
            listOf(Graph(commands, commands, commands), Graph(setOf("digger"), commands, commands), Graph(emptySet(), commands, commands)),
            graphs,
        )
    }

    @Test
    fun changedTestsUseBothRetainedPackagesAndRejectTamperingBeforeExtraction() = setup(object {
        val project = directory.resolve("work-cards-cli")
        val planned = directory.resolve("build/planned").apply { mkdirs() }
        val inputs = npmPackages.mapValues { "a".repeat(64) }
        val previous = cliPlan("1.0.0", inputs, null)
        val build = verificationBuild(setOf("work-cards")).withArguments("checkRelease", "-Pversion=2.0.0", "--build-cache")
        val test = project.resolve("src/jvmTest/java/NativeDistributionTest.java")
        val native = directory.resolve("published/1.0.0/work-cards-1.0.0-linux-x64.zip")
        val jvm = directory.resolve("published/1.0.0/work-cards-1.0.0.zip")
    }) {
        planned.resolve(CLI_RECORD).writeText(cliPlan("2.0.0", inputs, previous).record())
        native.launcher("work-cards", "native")
        jvm.launcher("work-cards-1.0.0/bin/work-cards", "jvm")
        listOf(native, jvm).forEach { archive ->
            val digest = planned.resolve("cli-checksums/${archive.name}.sha256")
            digest.parentFile.mkdirs()
            digest.writeText(archive.digest())
        }
        test.parentFile.mkdirs()
        test.writeText(
            """
            import java.nio.file.*;
            import static org.junit.jupiter.api.Assertions.assertEquals;
            class NativeDistributionTest {
                @org.junit.jupiter.api.Test void verify() throws Exception {
                    assertEquals("1.0.0", System.getProperty("packageVersion"));
                    assertEquals("native", Files.readString(Path.of(System.getProperty("nativeCommand"))));
                    assertEquals("jvm", Files.readString(Path.of(System.getProperty("jvmCommand"))));
                }
            }
            """.trimIndent(),
        )
    } exercise {
        val first = build.build()
        val warm = build.build()
        check(project.resolve("build/retained").deleteRecursively())
        val extra = """assertEquals("work-cards-1.0.0.zip.sha256", Path.of(System.getProperty("jvmChecksum")).getFileName().toString());"""
        test.writeText(test.readText().replace("throws Exception {", "throws Exception { $extra"))
        val changed = build.build()
        planned.resolve("cli-checksums/${native.name}.sha256").writeText("f".repeat(64))
        native.launcher("work-cards", "modified")
        val rejected = build.buildAndFail()
        check(planned.resolve("cli-checksums/${jvm.name}.sha256").delete())
        val missing = build.buildAndFail()
        object {
            val downloads = listOf(first, warm, changed, rejected).map { it.task(":work-cards-cli:downloadCliArchives")?.outcome }
            val missingProof = missing.output
            val outcomes = listOf(first, warm, changed).map { it.task(":work-cards-cli:nativeDistributionTest")?.outcome }
            val failure = rejected.output
        }
    } verify { result ->
        assertEquals(listOf(TaskOutcome.SUCCESS, TaskOutcome.UP_TO_DATE, TaskOutcome.SUCCESS), result.outcomes)
        assertEquals(listOf(TaskOutcome.SUCCESS, TaskOutcome.UP_TO_DATE, TaskOutcome.FROM_CACHE, TaskOutcome.SUCCESS), result.downloads)
        assertContains(result.missingProof, "work-cards-1.0.0.zip.sha256")
        assertContains(result.failure, "Wrong digest for work-cards-1.0.0-linux-x64.zip")
        assertEquals("native", project.resolve("build/installed native é/work-cards").readText())
    }

    private fun File.launcher(path: String, contents: String) {
        parentFile.mkdirs()
        ZipOutputStream(outputStream()).use {
            it.putNextEntry(ZipEntry(path))
            it.write(contents.toByteArray())
        }
    }

    private data class Graph(val links: Set<String>, val parity: Set<String>, val launchers: Set<String>)

    private fun verificationBuild(commands: Set<String>): GradleRunner {
        val project = directory.apply { writeApprovedPublication("com.zegreatrob.tools") }
        commands.forEach { project.resolve("$it-cli").mkdirs() }
        project.resolve("settings.gradle.kts").writeText(commands.joinToString("\n") { """include("$it-cli")""" })
        project.resolve("settings.gradle.kts").appendText("\nbuildCache { local { directory = file(\"cache\") } }")
        project.resolve("build.gradle.kts").writeText(
            """
            import com.zegreatrob.tools.plugins.configureNativeVerification
            import com.zegreatrob.tools.plugins.plannedCliVerification
            import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

            plugins { id("org.jetbrains.kotlin.multiplatform") apply false }
            val plan = plannedCliVerification(rootDir)
            subprojects {
                apply(plugin = "org.jetbrains.kotlin.multiplatform")
                extensions.getByType<KotlinMultiplatformExtension>().jvm()
                repositories { mavenCentral() }
                dependencies {
                    add("jvmTestImplementation", "org.junit.jupiter:junit-jupiter:5.13.4")
                    add("jvmTestRuntimeOnly", "org.junit.platform:junit-platform-launcher:1.13.4")
                }
                // Substitute local bytes for GitHub while preserving the real Gradle inputs and outputs.
                tasks.withType<com.zegreatrob.tools.plugins.DownloadCliArchives>().configureEach {
                    actions.clear()
                    val published = rootDir.resolve("published")
                    doLast {
                        listOf(nativeArchive, jvmArchive).forEach { archive ->
                            val file = archive.get().asFile
                            published.resolve(version.get()).resolve(file.name).copyTo(file, overwrite = true)
                        }
                    }
                }
                val link = tasks.register("linkReleaseExecutableLinuxX64")
                val archive = tasks.register<Zip>("nativeZip") { from(link) }
                val checksum = tasks.register("nativeZipChecksum") { inputs.files(archive) }
                configureNativeVerification("linuxX64", name.removeSuffix("-cli"), archive, checksum, plan)
                tasks.register<Zip>("jvmDistZip")
                tasks.register("jvmDistZipChecksum")
                tasks.register<Sync>("installJvmDist")
            }
            tasks.register("checkRelease") {
                dependsOn(subprojects.map { it.tasks.named("nativeDistributionTest") })
                dependsOn(":work-cards-cli:extractNative")
            }
            """.trimIndent(),
        )
        return GradleRunner.create().withProjectDir(project).withPluginClasspath()
    }
}
