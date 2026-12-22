package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.io.File
import java.security.MessageDigest

class RootSelectivePublicationFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `local verification rejects a retained artifact replaced between planning and staging`() = setup(object {
        val assets = projectDir("assets")
    }) {
        changePlatformAfterUniformRelease(portable = true)
        deliveredUniformRelease(assets)
        optIn("""selectivePublication(file("assets/release.record"), file("repo"), mapOf("central" to file("repo")))""")
        runRoot("planSelectivePublication", "--candidate=4")
        fileUnderProject("repo/sample/other/1/other-1.pom").appendText("\n<!-- substituted -->")
    } exercise {
        runRoot("stageSelectivePublication", failure = true)
    } verify { result ->
        result.output.contains("Delivery mismatch at central for sample:other:1 (pom)").assertIsEqualTo(true, result.output)
        result.tasks.assertIsEqualTo(emptyList())
    }

    private fun deliveredUniformRelease(assets: File) {
        fun File.hash() = MessageDigest.getInstance("SHA-256").digest(readBytes()).toHexString()
        val record = fileUnderProject("previous.record").copyTo(assets.resolve("release.record"))
        val repo = projectDir("repo")
        assets.resolve("delivery.tsv").writeText(
            repo.walk().filter { it.extension in setOf("pom", "module", "jar") }
                .joinToString("\n", "delivered-v1\t${record.hash()}\n") { "central\t${it.relativeTo(repo)}\t${it.hash()}" },
        )
    }

    @Test
    fun `GitHub planning accepts published evidence and invalidates the plan on draft or failed download`() = setup(object {
        val bin = projectDir("bin")
        val plan = fileUnderProject("build/selective/plan.tsv")
        val assets = projectDir("assets")
        fun planFrom(tag: String, task: String = "planSelectivePublication") = GradleRunner.create().withProjectDir(testProjectDir)
            .withPluginClasspath(listOf(File(System.getProperty("fingerprint.jar"))))
            .withEnvironment(System.getenv() + mapOf("GH_TOKEN" to "test", "PATH" to "$bin:${System.getenv("PATH")}"))
            .withArguments(task, "--candidate=4", "-Pprevious=$tag")
    }) {
        changePlatformAfterUniformRelease(portable = true)
        deliveredUniformRelease(assets)
        writeProjectFile(
            "bin/gh",
            """
            #!/bin/sh
            test "${'$'}GH_TOKEN" = test || exit 1
            case "$2:$3" in
              view:2) echo true ;;
              view:1|view:3) echo false ;;
              download:1) cp "assets/$5" "$7" ;;
              download:3) cp "assets/$5" "$7"; echo attempt >> attempts; exit 1 ;;
              *) exit 1 ;;
            esac
            """,
        ).setExecutable(true)
        optIn("""selectivePublication(property("previous").toString(), file("repo"), mapOf("central" to file("repo")))""")
    } exercise {
        planFrom("1").build()
        val decisions = plan.readLines()
        val draft = planFrom("2", "planSelectivePub").buildAndFail()
        val stale = plan.exists()
        val failed = planFrom("3").buildAndFail()
        object {
            val assignments = decisions
            val draftOutput = draft.output
            val planSurvivedDraft = stale
            val failedOutput = failed.output
        }
    } verify { result ->
        result.assignments.any { it.startsWith("sample:other\t1\tretain") }.assertIsEqualTo(true, result.assignments.toString())
        result.draftOutput.contains("Release 2 is not published").assertIsEqualTo(true, result.draftOutput)
        result.planSurvivedDraft.assertIsEqualTo(false)
        result.failedOutput.contains("3 release.record unavailable after two attempts").assertIsEqualTo(true, result.failedOutput)
        fileUnderProject("attempts").readLines().size.assertIsEqualTo(2)
        plan.exists().assertIsEqualTo(false)
    }

    @Test
    fun `root version override cannot tag a different version from the staged candidate`() = setup(object {}) {
        changePlatformAfterUniformRelease()
        localReleaseTasks()
        runRoot("planSelectivePublication", "-Pversion=1", "--candidate=2")
    } exercise {
        runRoot("release", "-Pversion=2", "-PoverrideVersion=3", "-PstageBeforeTag=true", failure = true)
    } verify { result ->
        result.output.contains("Root version 3 differs from planned candidate 2").assertIsEqualTo(true, result.output)
        result.tasks.assertIsEqualTo(emptyList())
    }

    @Test
    fun `snapshot release skips selective staging even without a plan`() = setup(object {}) {
        compositeSettings()
        optIn()
        buildFile.appendText("\ntasks.register(\"release\") { enabled = false }")
    } exercise {
        runRoot("release", "-Pversion=2-SNAPSHOT", "-PstageBeforeTag=true")
    } verify { result ->
        result.tasks.map { it.path to it.outcome }.assertIsEqualTo(listOf(":release" to TaskOutcome.SKIPPED))
    }

    @Test
    fun `only the planned candidate can stage before tagging while ordinary releases stay independent`() = setup(object {}) {
        changePlatformAfterUniformRelease()
        localReleaseTasks()
        runRoot("planSelectivePublication", "-Pversion=1", "--candidate=2")
    } exercise {
        val ordinary = runRoot("release", "-Pversion=3")
        val mismatch = runRoot("release", "-Pversion=3", "-PstageBeforeTag=true", failure = true)
        val selective = runRoot("release", "-Pversion=2", "-PstageBeforeTag=true")
        Triple(ordinary, mismatch, selective)
    } verify { (ordinary, mismatch, selective) ->
        mismatch.output.contains("Stale selective publication plan").assertIsEqualTo(true, mismatch.output)
        mismatch.tasks.assertIsEqualTo(emptyList())
        ordinary.tasks.map { it.path }.assertIsEqualTo(listOf(":tag", ":release"))
        selective.tasks.map { it.path }.filter { "ToSelectiveRepository" in it || it == ":tag" || it == ":release" }
            .assertIsEqualTo(
                listOf(
                    ":libraries:bom:publishMainPublicationToSelectiveRepository",
                    ":plugins:plugin:publishPluginMavenPublicationToSelectiveRepository",
                    ":tag",
                    ":release",
                ),
            )
        selective.output.contains("resolved sample:bom:2").assertIsEqualTo(true)
    }

    @Test
    fun `missing assignment names the managed coordinate instead of using the uniform version`() = setup(object {}) {
        writeProject(
            buildScript = """
            import com.zegreatrob.tools.publicationDependency
            plugins { id("com.zegreatrob.tools.fingerprint") }
            version = "1"
            fingerprintConfig { assignedVersions.set(mapOf("sample:plugin" to "2")) }
            publicationDependency("sample:missing")
            """,
        )
    } exercise {
        runRoot("help", failure = true)
    } verify { result ->
        result.output.contains("Missing selective publication assignment for sample:missing")
            .assertIsEqualTo(true, result.output)
    }

    @Test
    fun `advanced plugin publishes and injects the retained platform in an independent build`() = setup(object {}) {
        changePlatformAfterUniformRelease(portable = true)
        runRoot("planSelectivePublication", "--candidate=2")
        runRoot("stageSelectivePublication")
        fileUnderProject("build/selective/release.record").copyTo(fileUnderProject("previous.record"), overwrite = true)
        check(fileUnderProject("build/selective").deleteRecursively())
        writeProjectFile("plugins/plugin/src/main/resources/bom.txt", "\$bom")
        writeProjectFile(
            "plugins/plugin/src/main/java/sample/Example.java",
            """
            package sample;
            import org.gradle.api.*;
            public class Example implements Plugin<Project> {
                public void apply(Project project) {
                    try (var input = Example.class.getResourceAsStream("/bom.txt")) {
                        var dependencies = project.getDependencies();
                        dependencies.add("implementation", dependencies.platform(new String(input.readAllBytes())));
                    } catch (java.io.IOException e) { throw new RuntimeException(e); }
                }
            }
            """,
        )
        runRoot("planSelectivePublication", "--candidate=3")
        runRoot("stageSelectivePublication")
        writeProjectFile("consumer/settings.gradle", "")
        writeProjectFile(
            "consumer/build.gradle",
            """
            buildscript {
                repositories { maven { url = uri('../repo') } }
                dependencies { classpath 'sample:plugin:3' }
            }
            apply plugin: 'java'
            apply plugin: sample.Example
            repositories { maven { url = uri('../repo') } }
            """,
        )
    } exercise {
        consumerClasspath()
    } verify { consumer ->
        consumer.output.lines().filter { "sample:bom" in it }.map { it.substringAfter("sample:") }
            .assertIsEqualTo(listOf("bom:2"))
        fileUnderProject("repo/sample/plugin/3/plugin-3.pom").readLines().map { it.trim() }.filter { it.startsWith("<version>") }
            .assertIsEqualTo(listOf("<version>3</version>", "<version>2</version>"))
    }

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
    fun `retry finishes an interrupted plugin upload without rewriting the platform and replay skips both`() = setup(object {
        val platform = testProjectDir.resolve("repo/sample/bom/2/bom-2.pom")
        val plugin = testProjectDir.resolve("repo/sample/plugin/2/plugin-2.jar")
        val interrupt = fileUnderProject("interrupt")
        val foreign = writeProjectFile("repo/.selective-foreign/file", "unrelated")
    }) {
        changePlatformAfterUniformRelease()
        fileUnderProject("plugins/plugin/build.gradle.kts").appendText(
            """

            tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenRepository>().configureEach {
                val signal = file("../../interrupt")
                doFirst {
                    if (signal.exists()) {
                        val partial = File(repository.url).resolve("sample/plugin/2/plugin-2.jar")
                        partial.parentFile.mkdirs()
                        partial.writeText("partial")
                        error("interrupted plugin upload")
                    }
                }
            }
            """,
        )
        writeProjectFile("consumer/settings.gradle", "")
        writeProjectFile(
            "consumer/build.gradle",
            """
            plugins { id 'java' }
            repositories { maven { url = uri('../repo') } }
            dependencies { implementation 'sample:plugin:+' }
            tasks.register('resolvePlugin', Copy) {
                from configurations.compileClasspath
                into 'resolved'
            }
            """,
        )
        runRoot("planSelectivePublication", "--candidate=2")
        interrupt.createNewFile()
        val failure = runRoot("stageSelectivePublication", failure = true)
        check("interrupted plugin upload" in failure.output) { failure.output }
        check(platform.setLastModified(1000000L))
        check(!plugin.exists())
        interrupt.delete()
    } exercise {
        val retry = runRoot("stageSelectivePublication")
        GradleRunner.create().withProjectDir(projectDir("consumer")).withArguments("resolvePlugin").build()
        retry to runRoot("stageSelectivePublication")
    } verify { (retry, replay) ->
        foreign.readText().assertIsEqualTo("unrelated")
        foreign.parentFile.parentFile.list().orEmpty().filter { it.startsWith(".selective-") }
            .assertIsEqualTo(listOf(".selective-foreign"))
        fileUnderProject("repo/sample/plugin/maven-metadata.xml").readLines().map { it.trim() }
            .filter { it.startsWith("<latest>") || it.startsWith("<version>") }
            .assertIsEqualTo(listOf("<latest>2</latest>", "<version>1</version>", "<version>2</version>"))
        platform.lastModified().assertIsEqualTo(1000000L)
        retry.task(":plugins:plugin:publishPluginMavenPublicationToSelectiveRepository")?.outcome
            .assertIsEqualTo(TaskOutcome.SUCCESS)
        plugin.readBytes().contentEquals(fileUnderProject("consumer/resolved/plugin-2.jar").readBytes())
            .assertIsEqualTo(true)
        replay.tasks.filter { "ToSelectiveRepository" in it.path }.map { it.outcome }
            .assertIsEqualTo(listOf(TaskOutcome.SKIPPED, TaskOutcome.SKIPPED))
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
    fun `a failed platform upload blocks the plugin and tagging even with continue enabled`() = setup(object {}) {
        changePlatformAfterUniformRelease()
        fileUnderProject("libraries/bom/build.gradle.kts").appendText(
            """

            tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenRepository>().configureEach { doFirst { error("platform upload failed") } }
            """,
        )
        localReleaseTasks()
        runRoot("planSelectivePublication", "--candidate=2")
    } exercise {
        runRoot("release", "-Pversion=2", "-PstageBeforeTag=true", "--continue", failure = true)
    } verify { result ->
        result.task(":libraries:bom:publishMainPublicationToSelectiveRepository")?.outcome
            .assertIsEqualTo(TaskOutcome.FAILED, result.output)
        result.tasks.map { it.path }.filter { it.startsWith(":plugins:plugin:") || it == ":tag" }.assertIsEqualTo(emptyList())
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

    private fun localReleaseTasks() {
        buildFile.appendText(
            """

            findProperty("overrideVersion")?.let { version = it }
            val tag = tasks.register("tag") { doLast { println("tagging") } }
            tasks.register("release") { dependsOn(tag) }
            """,
        )
    }

    private fun compositeSettings() {
        settingsFile.writeText("includeBuild(\"plugins\")\nincludeBuild(\"libraries\")")
        writeProjectFile("libraries/settings.gradle.kts", "include(\"bom\", \"other\")")
        writeProjectFile("plugins/settings.gradle.kts", "include(\"plugin\")")
        projectDir("plugins/plugin")
        projectDir("libraries/bom")
        projectDir("libraries/other")
    }

    private fun changePlatformAfterUniformRelease(portable: Boolean = false) {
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
            import com.zegreatrob.tools.publicationDependency
            plugins { `java-gradle-plugin`; `maven-publish` }
            repositories.maven { url = uri("../../repo") }
            configurations.configureEach { resolutionStrategy.useGlobalDependencySubstitutionRules = false }
            val bom = publicationDependency("sample:bom")
            dependencies { implementation(platform(bom)) }
            tasks.processResources {
                inputs.property("bom", bom)
                filesMatching("bom.txt") { expand("bom" to bom) }
            }
            tasks.jar {
                val graph = configurations.compileClasspath.get().incoming.resolutionResult
                doFirst { graph.allComponents.forEach { println("resolved " + it.id.displayName) } }
            }
            """,
        )
        runRoot(":libraries:bom:publish", ":libraries:other:publish")
        if (portable) {
            optIn("""selectivePublication(file("previous.record"), file("repo"))""")
            runRoot("captureUniformRelease", "--uniform-version=1", ":plugins:plugin:publish")
            fileUnderProject("build/uniform.record").copyTo(fileUnderProject("previous.record"))
        } else {
            runRoot(":libraries:generatePublicationFingerprints", ":plugins:generatePublicationFingerprints", ":plugins:plugin:publish")
            for (build in listOf("libraries", "plugins")) {
                fileUnderProject("$build/build/publication-fingerprints.tsv").copyTo(fileUnderProject("previous/$build.tsv"))
            }
            optIn()
        }
        fileUnderProject("libraries/bom/build.gradle.kts").appendText("\ndependencies { constraints { api(\"sample:external:1\") } }")
    }

    private fun optIn(declaration: String = """selectivePublication(file("previous"), file("repo"), uniformVersion = "1")""") {
        writeBuild(
            """
            import com.zegreatrob.tools.selectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { includedBuilds.set(setOf("plugins", "libraries")) }
            $declaration
            """,
        )
    }
}
