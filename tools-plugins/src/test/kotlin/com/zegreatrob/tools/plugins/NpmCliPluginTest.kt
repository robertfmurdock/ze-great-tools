package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import groovy.json.JsonSlurper
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NpmCliPluginTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun npmMetadataCanBeConfiguredBeforeKotlinTargetsAreDeclared() = setup(object {
        init {
            directory.resolve("settings.gradle.kts").writeText(
                """
                rootProject.name = "fixture"
                dependencyResolutionManagement { repositories { mavenCentral() } }
                """.trimIndent(),
            )
            directory.resolve("build.gradle.kts").writeText(
                """
                plugins {
                    id("com.zegreatrob.tools.plugins.npm-cli")
                    id("org.jetbrains.kotlin.multiplatform")
                }
                npmCli {
                    packageName.set("@continuous-excellence/fixture")
                    description.set("Fixture CLI")
                }
                kotlin {
                    js { nodejs() }
                }
                """.trimIndent(),
            )
        }
        val build = GradleRunner.create()
            .withProjectDir(directory)
            .withPluginClasspath()
            .withArguments("jsPackageJson", "--configuration-cache")
    }) exercise {
        build.build()
        build.build()
    } verify { result ->
        assertTrue(result.output.contains("Reusing configuration cache."))
        val packageJson = JsonSlurper().parse(directory.resolve("build/js/packages/fixture/package.json")) as Map<*, *>
        assertEquals("@continuous-excellence/fixture", packageJson["name"])
        assertEquals("Fixture CLI", packageJson["description"])
    }

    @Test
    fun packageJsonRequiresNodeThatSupportsInlineRegexModifiers() = setup(object {
        init {
            directory.resolve("settings.gradle.kts").writeText(
                """
                rootProject.name = "fixture"
                dependencyResolutionManagement { repositories { mavenCentral() } }
                """.trimIndent(),
            )
            directory.resolve("build.gradle.kts").writeText(
                """
                plugins {
                    id("com.zegreatrob.tools.plugins.npm-cli")
                    id("org.jetbrains.kotlin.multiplatform")
                }
                kotlin {
                    js { nodejs() }
                }
                """.trimIndent(),
            )
        }
        val build = GradleRunner.create()
            .withProjectDir(directory)
            .withPluginClasspath()
            .withArguments("jsPackageJson")
    }) exercise {
        build.build()
    } verify {
        val packageJson = JsonSlurper().parse(directory.resolve("build/js/packages/fixture/package.json")) as Map<*, *>
        assertEquals(mapOf("node" to ">=23.0.0"), packageJson["engines"])
    }

    @Test
    fun snapshotDryRunUsesTheBuiltArchiveOnCacheReuse() = publishArchive(
        "1.2.3-SNAPSHOT",
        listOf("--dry-run", "--access", "public", "--tag", "snapshot"),
    )

    @Test
    fun releaseUsesTheBuiltArchiveWithProvenanceOnCacheReuse() = publishArchive(
        "1.2.3",
        listOf("--access", "public", "--provenance"),
    )

    private fun publishArchive(version: String, options: List<String>) = setup(object {
        val build = npmBuild("jsPublish", version)
        val archive = directory.resolve("build/distributions/fixture-js.tgz")
    }) exercise {
        build.build()
        build.build()
    } verify { result ->
        assertTrue(result.output.contains("Reusing configuration cache."))
        assertTrue(archive.isFile)
        val unpacked = directory.resolve("unpacked/package")
        assertEquals("readme", unpacked.resolve("README.md").readText())
        assertEquals("license", unpacked.resolve("LICENSE").readText())
        assertEquals("console.log('fixture')", unpacked.resolve("kotlin/main.js").readText())
        val expected = listOf("publish", archive.canonicalPath) + options
        assertEquals(expected + expected, directory.resolve("npm-args.txt").readLines())
    }

    @Test
    fun linkingMakesTheReadmeAndLicenseAvailableInTheLinkedDirectory() = setup(object {
        val build = npmBuild("jsLink", "1.2.3")
    }) exercise {
        build.build()
    } verify {
        assertEquals(listOf("link"), directory.resolve("npm-args.txt").readLines())
        val linked = File(directory.resolve("npm-directory.txt").readText().trim())
        assertEquals(directory.resolve("build/js/packages/fixture").canonicalFile, linked.canonicalFile)
        assertEquals("readme", linked.resolve("README.md").readText())
        assertEquals("license", linked.resolve("LICENSE").readText())
    }

    private fun npmBuild(task: String, version: String): GradleRunner {
        val npm = directory.resolve("npm").apply {
            writeText(
                """
                #!/bin/sh
                set -eu
                if [ "$1" = publish ]; then
                    mkdir -p '${directory.resolve("unpacked")}'
                    tar -xzf "$2" -C '${directory.resolve("unpacked")}'
                fi
                pwd > '${directory.resolve("npm-directory.txt")}'
                printf '%s\n' "$@" >> '${directory.resolve("npm-args.txt")}'
                """.trimIndent(),
            )
            setExecutable(true)
        }
        directory.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"")
        directory.resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("org.jetbrains.kotlin.multiplatform")
                id("com.zegreatrob.tools.plugins.npm-cli")
            }
            version = "$version"
            kotlin {
                js {
                    nodejs()
                    binaries.executable()
                }
            }
            afterEvaluate {
                tasks.named<Exec>("$task") { executable = "${npm.absolutePath}" }
            }
            """.trimIndent(),
        )
        directory.resolve("README.md").writeText("readme")
        directory.resolve("LICENSE").writeText("license")
        val packageDir = directory.resolve("build/js/packages/fixture")
        packageDir.resolve("kotlin").mkdirs()
        packageDir.resolve("kotlin/main.js").writeText("console.log('fixture')")
        packageDir.resolve("package.json").writeText("""{"name":"fixture","version":"$version"}""")
        return GradleRunner.create()
            .withProjectDir(directory)
            .withPluginClasspath()
            .withArguments(task, "--configuration-cache", "-x", "jsPackageJson", "-x", "kotlinNpmInstall", "-x", "jsProductionExecutableCompileSync")
    }
}
