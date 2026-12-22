package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.io.File

class RootSelectivePublicationFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `root stages the changed platform before the plugin resolves it and retains the independent library`() = setup(object {}) {
        changePlatformAfterUniformRelease()
    } exercise {
        runRoot("planSelectivePublication", "--candidate=2")
        runRoot("stageSelectivePublication", "--parallel")
    } verify { staged ->
        staged.tasks.map { it.path }.filter { "ToSelectiveRepository" in it }
            .assertIsEqualTo(listOf(":libraries:bom:publishMainPublicationToSelectiveRepository", ":plugins:plugin:publishPluginMavenPublicationToSelectiveRepository"))
        staged.output.contains("resolved sample:bom:2").assertIsEqualTo(true)
        fileUnderProject("repo/sample/plugin/2/plugin-2.pom").readLines().map { it.trim() }.filter { it.startsWith("<version>") }
            .assertIsEqualTo(listOf("<version>2</version>", "<version>2</version>"))
    }

    @Test
    fun `source changes after planning stop staging before any upload`() = setup(object {}) {
        changePlatformAfterUniformRelease()
        runRoot("planSelectivePublication", "--candidate=2")
        writeProjectFile("plugins/plugin/src/main/resources/build/new.txt", "unplanned content")
    } exercise {
        runRoot("stageSelectivePublication", failure = true)
    } verify { result ->
        result.output.contains("Stale selective publication plan").assertIsEqualTo(true, result.output)
        result.tasks.filter { "ToSelectiveRepository" in it.path }.assertIsEqualTo(emptyList())
    }

    @Test
    fun `a failed platform upload blocks the plugin even with continue enabled`() = setup(object {}) {
        changePlatformAfterUniformRelease()
        fileUnderProject("libraries/bom/build.gradle.kts").appendText(
            """

            tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenRepository>().configureEach { doFirst { error("platform upload failed") } }
            """,
        )
        runRoot("planSelectivePublication", "--candidate=2")
    } exercise {
        runRoot("stageSelectivePublication", "--continue", failure = true)
    } verify { result ->
        result.task(":libraries:bom:publishMainPublicationToSelectiveRepository")?.outcome
            .assertIsEqualTo(TaskOutcome.FAILED, result.output)
        result.tasks.map { it.path }.filter { it.startsWith(":plugins:plugin:") }.assertIsEqualTo(emptyList())
    }

    @Test
    fun `listing tasks preserves the plan for staging`() = setup(object {}) {
        changePlatformAfterUniformRelease()
        runRoot("planSelectivePublication", "--candidate=2")
    } exercise {
        runRoot("tasks", "--all")
        runRoot("stageSelectivePublication")
    } verify { result ->
        result.task(":stageSelectivePublication")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `staging without a plan directs the owner to plan first`() = setup(object {}) {
        compositeSettings()
        optIn()
    } exercise {
        runRoot("stageSelectivePublication", failure = true)
    } verify { result ->
        result.output.contains("Missing selective publication plan. Run planSelectivePublication first.")
            .assertIsEqualTo(true, result.output)
    }

    private fun runRoot(vararg args: String, failure: Boolean = false) = GradleRunner.create().withProjectDir(testProjectDir)
        .withPluginClasspath(listOf(File(System.getProperty("fingerprint.jar"))))
        .withArguments(*args, "--no-watch-fs")
        .let { if (failure) it.buildAndFail() else it.build() }

    private fun compositeSettings() {
        settingsFile.writeText("includeBuild(\"plugins\")\nincludeBuild(\"libraries\")")
        writeProjectFile("libraries/settings.gradle.kts", "include(\"bom\", \"other\")")
        writeProjectFile("plugins/settings.gradle.kts", "include(\"plugin\")")
        projectDir("plugins/plugin")
        projectDir("libraries/bom")
        projectDir("libraries/other")
    }

    private fun changePlatformAfterUniformRelease() {
        compositeSettings()
        for (build in listOf("libraries", "plugins")) {
            writeProjectFile(
                "$build/build.gradle.kts",
                """
                plugins { id("com.zegreatrob.tools.fingerprint") }
                allprojects { group = "sample"; version = "1" }
                subprojects {
                    pluginManager.withPlugin("maven-publish") {
                        extensions.configure<PublishingExtension> { repositories.maven { name = "Initial"; url = uri("../../repo") } }
                    }
                }
                """,
            )
        }
        for (name in listOf("bom", "other")) {
            writeProjectFile(
                "libraries/$name/build.gradle.kts",
                """
                plugins { `java-platform`; `maven-publish` }
                publishing { publications.create<MavenPublication>("main") { from(components["javaPlatform"]) } }
                """,
            )
        }
        writeProjectFile(
            "plugins/plugin/build.gradle.kts",
            """
            import com.zegreatrob.tools.fingerprint.FingerprintExtension
            plugins { `java-gradle-plugin`; `maven-publish` }
            repositories.maven { url = uri("../../repo") }
            configurations.configureEach { resolutionStrategy.useGlobalDependencySubstitutionRules = false }
            val versions = rootProject.extensions.getByType<FingerprintExtension>().assignedVersions.get()
            val platformVersion = versions.getOrDefault("sample:bom", rootProject.version.toString())
            dependencies { implementation(platform("sample:bom:" + platformVersion)) }
            tasks.jar {
                inputs.property("platform", platformVersion)
                val graph = configurations.compileClasspath.get().incoming.resolutionResult
                doFirst { graph.allComponents.forEach { println("resolved " + it.id.displayName) } }
            }
            """,
        )
        runRoot(":libraries:bom:publish", ":libraries:other:publish")
        runRoot(":libraries:generatePublicationFingerprints", ":plugins:generatePublicationFingerprints", ":plugins:plugin:publish")
        for (build in listOf("libraries", "plugins")) {
            fileUnderProject("$build/build/publication-fingerprints.tsv").copyTo(fileUnderProject("previous/$build.tsv"))
        }
        fileUnderProject("libraries/bom/build.gradle.kts").appendText("\ndependencies { constraints { api(\"sample:external:1\") } }")
        optIn()
    }

    private fun optIn() {
        writeBuild(
            """
            import com.zegreatrob.tools.selectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { includedBuilds.set(setOf("plugins", "libraries")) }
            selectivePublication(file("previous"), file("repo"), uniformVersion = "1")
            """,
        )
    }
}
