package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import groovy.json.JsonSlurper
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NpmCliPluginTest {
    private val kotlinPlugin = "org.jetbrains.kotlin.multiplatform"
    private val npmPlugin = "com.zegreatrob.tools.plugins.npm-cli"

    @TempDir
    lateinit var directory: File

    @Test
    fun npmMetadataCanBeConfiguredBeforeKotlinTargetsAreDeclared() = setup(object {
        val build = cli(
            "fixture",
            plugins = listOf(npmPlugin, kotlinPlugin),
            beforeTargets = """
                npmCli {
                    packageName.set("@continuous-excellence/renamed")
                    description.set("Fixture CLI")
                }
            """.trimIndent(),
        ).withArguments("jsPackageJson", "--configuration-cache")
    }) exercise {
        build.build()
        build.build()
    } verify { result ->
        assertTrue(result.output.contains("Reusing configuration cache."))
        val metadata = packageJson("fixture")
        assertEquals("@continuous-excellence/renamed", metadata["name"])
        assertEquals("@continuous-excellence/renamed", metadata["package-name"])
        assertEquals("Fixture CLI", metadata["description"])
    }

    @Test
    fun packageJsonRequiresNodeThatSupportsInlineRegexModifiers() = setup(object {
        val build = cli("fixture").withArguments("jsPackageJson")
    }) exercise {
        build.build()
    } verify {
        assertEquals(mapOf("node" to ">=23.0.0"), packageJson("fixture")["engines"])
    }

    @Test
    fun hyphenatedModuleKeepsTheCommandNameInItsNpmPackageAndBin() = setup(object {
        val build = cli("sample-tool-cli").withArguments("jsPackageJson")
    }) exercise {
        build.build()
    } verify {
        val metadata = packageJson("sample-tool-cli")
        assertEquals("@continuous-excellence/sample-tool", metadata["name"])
        assertEquals(mapOf("sample-tool" to "kotlin/bin/sample-tool"), metadata["bin"])
        assertEquals("command-line-tools", (metadata["repository"] as Map<*, *>)["directory"])
    }

    @Test
    fun jsAndJvmBundleLocalHelpAndOnlyTheNamedGuide() = setup(object {
        val guide = directory.resolve("tools/sample-tool-guide/src/commonMain/resources/help").apply { mkdirs() }
        val build = cli("sample-tool-cli", afterTargets = "includeCliGuide()")
            .withArguments("jsProcessResources", "jvmProcessResources", "--configuration-cache")

        init {
            guide.resolve("sample-tool-guide.md").writeText("guide")
            guide.resolve("other.md").writeText("unrelated")
            project.resolve("src/commonMain/resources/help").mkdirs()
            project.resolve("src/commonMain/resources/help/local.md").writeText("local")
        }
    }) exercise {
        build.build()
    } verify {
        listOf("js", "jvm").forEach { target ->
            val help = project.resolve("build/processedResources/$target/main/help")
            assertEquals(setOf("local.md", "sample-tool-guide.md"), help.list()?.toSet(), target)
            assertEquals("guide", help.resolve("sample-tool-guide.md").readText())
        }
    }

    @Test
    fun rebuildingKeepsTheAlreadyLinkedCommandRunnableAndUpToDate() = setup(object {
        val launcher = project.resolve("src/jsMain/resources/bin/fixture")
        val linkedCommand = prefix.resolve("bin/fixture")
        val build = cli("fixture")

        init {
            launcher.parentFile.mkdirs()
            launcher.writeText("#!/usr/bin/env node\nconsole.log('original')")
        }
    }) exercise {
        build.distribute("jsLink")
        val original = linkedCommand.launch()
        launcher.writeText("#!/usr/bin/env node\nconsole.log('rebuilt')")
        build.distribute("jsCliTar")
        original to linkedCommand.launch()
    } verify { launches ->
        assertEquals(Launch(0, "original") to Launch(0, "rebuilt"), launches)
    }

    @Test
    fun linkingMakesTheReadmeAndLicenseAvailableInTheLinkedDirectory() = setup(object {
        val build = cli("fixture")
        val linked = prefix.resolve("lib/node_modules/@continuous-excellence/fixture")

        init {
            project.resolve("src/jsMain/resources/bin").mkdirs()
            project.resolve("src/jsMain/resources/bin/fixture").writeText("#!/usr/bin/env node")
        }
    }) exercise {
        build.distribute("jsLink")
    } verify {
        assertEquals(project.resolve("build/js/packages/fixture").canonicalFile, linked.canonicalFile)
        assertEquals("readme", linked.resolve("README.md").readText())
        assertEquals("license", linked.resolve("LICENSE").readText())
    }

    @Test
    fun snapshotDryRunUsesTheBuiltArchiveOnCacheReuse() = publishArchive(
        "1.2.3-SNAPSHOT",
        listOf("--dry-run", "--access", "public", "--tag", "snapshot"),
        plugins = listOf(npmPlugin, kotlinPlugin),
    )

    @Test
    fun releaseUsesTheBuiltArchiveWithProvenanceOnCacheReuse() = publishArchive(
        "1.2.3",
        listOf("--access", "public", "--provenance"),
        plugins = listOf(kotlinPlugin, npmPlugin),
    )

    private fun publishArchive(version: String, options: List<String>, plugins: List<String>) = setup(object {
        val unpacked = directory.resolve("unpacked").apply { mkdirs() }
        val first = directory.resolve("first")
        val npmArguments = directory.resolve("npm-args.txt")
        val archive = project.resolve("build/distributions/fixture-js.tgz")
        val npm = directory.resolve("npm").apply {
            writeText(
                """
                #!/bin/sh
                set -eu
                printf '%s\n' "$@" >> '$npmArguments'
                tar -xzf "$2" -C '$unpacked'
                """.trimIndent(),
            )
            setExecutable(true)
        }
        val build = cli(
            "fixture",
            version = version,
            plugins = plugins,
            beforeTargets = """tasks.named<Exec>("jsPublish") { executable = "$npm" }""",
        )

        init {
            project.resolve("src/jsMain/resources").mkdirs()
            project.resolve("src/jsMain/resources/main.js").writeText("console.log('fixture')")
        }
    }) exercise {
        build.distribute("jsPublish")
        Files.move(unpacked.toPath(), first.toPath())
        unpacked.mkdir()
        project.resolve("README.md").writeText("revised")
        build.distribute("jsPublish")
    } verify { result ->
        assertTrue(result.output.contains("Reusing configuration cache."))
        val expected = listOf("publish", archive.canonicalPath) + options
        assertEquals(expected + expected, npmArguments.readLines())
        assertEquals("readme", first.resolve("package/README.md").readText())
        assertEquals("revised", unpacked.resolve("package/README.md").readText())
        listOf(first, unpacked).forEach { publication ->
            assertEquals("license", publication.resolve("package/LICENSE").readText())
            assertEquals("console.log('fixture')", publication.resolve("package/kotlin/main.js").readText())
        }
    }

    private val project get() = directory.resolve("command-line-tools")
    private val prefix get() = directory.resolve("prefix")

    private fun packageJson(name: String) = JsonSlurper().parse(project.resolve("build/js/packages/$name/package.json")) as Map<*, *>

    private data class Launch(val exitCode: Int, val output: String)

    private fun File.launch(): Launch {
        val process = ProcessBuilder(absolutePath).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        return Launch(process.waitFor(), output.trim())
    }

    // The fixture ships JS resources directly. Keep Kotlin's actual resource processing and executable sync.
    private fun GradleRunner.distribute(task: String) = withEnvironment(
        System.getenv() + mapOf(
            "npm_config_prefix" to prefix.absolutePath,
            "npm_config_cache" to directory.resolve("cache").absolutePath,
            "npm_config_offline" to "true",
            "npm_config_ignore_scripts" to "true",
        ),
    ).withArguments(task, "--configuration-cache", "-x", "kotlinNpmInstall", "-x", "compileProductionExecutableKotlinJs").build()

    private fun cli(
        name: String,
        version: String = "1.2.3",
        plugins: List<String> = listOf(kotlinPlugin, npmPlugin),
        beforeTargets: String = "",
        afterTargets: String = "",
    ): GradleRunner {
        project.mkdirs()
        project.resolve("README.md").writeText("readme")
        project.resolve("LICENSE").writeText("license")
        project.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "$name"
            dependencyResolutionManagement { repositories { mavenCentral() } }
            """.trimIndent(),
        )
        project.resolve("build.gradle.kts").writeText(
            """
            import com.zegreatrob.tools.plugins.includeCliGuide

            plugins {
                ${plugins.joinToString("\n") { "id(\"$it\")" }}
            }
            version = "$version"
            $beforeTargets
            kotlin {
                js {
                    nodejs()
                    binaries.executable()
                }
                jvm()
            }
            $afterTargets
            """.trimIndent(),
        )
        return GradleRunner.create().withProjectDir(project).withPluginClasspath()
    }
}
