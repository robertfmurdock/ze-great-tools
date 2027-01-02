package com.zegreatrob.tools.deliverer

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DelivererTest {
    @TempDir
    lateinit var build: File

    @Test
    fun `without companions a changed library advances its BOM and retains unrelated versions`() = setup(object {
        val repository = build.resolve("trial")
        val plan = build.resolve("build/deliverer/plan.tsv")
    }) {
        build.resolve("settings.gradle.kts").writeText("""rootProject.name = "sample"""")
        build.resolve("build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.deliverer") }
            deliverer {
                candidateVersion.set("2")
                publication("example:api")
                publication("example:bom", "example:api")
                publication("example:cli")
                selective("base", "head", "jvm", file("previous.tsv"), file("comparison.tsv"))
                repository.set(file("trial"))
            }
            """.trimIndent(),
        )
        build.resolve("previous.tsv").writeText("release-v1\tbase\nexample:api\t1\nexample:bom\t1\nexample:cli\t0.9\n")
        build.resolve("comparison.tsv").writeText(
            "comparison-v1\tbase\thead\tjvm\nexample:api\tchanged\tfiles jar\nexample:bom\tunchanged\nexample:cli\tunchanged\n",
        )
    } exercise {
        runBuild("previewDelivery")
    } verify {
        plan.readLines().assertIsEqualTo(
            listOf(
                "example:api\t2\tADVANCE\tfiles jar",
                "example:bom\t2\tADVANCE\treferences example:api",
                "example:cli\t0.9\tRETAIN\tunchanged",
            ),
        )
        repository.exists().assertIsEqualTo(false)
    }

    @Test
    fun `uniform staging publishes a resolvable Maven library without comparison evidence`() = setup(object {
        val payload = build.resolve("library.jar")
    }) {
        payload.writeText("uniform")
        build.resolve("settings.gradle.kts").writeText("""rootProject.name = "sample"""")
        build.resolve("build.gradle.kts").writeText(
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.deliverer") }
            group = "example"
            publishing.publications.create<MavenPublication>("library") {
                artifactId = "api"
                artifact(file("library.jar"))
            }
            deliverer {
                candidateVersion.set("1")
                repository.set(file("trial"))
                mavenPublications()
            }
            repositories { maven { url = uri("trial") } }
            val consumer = configurations.create("consumer") { isTransitive = false }
            dependencies.add("consumer", "example:api:1")
            tasks.register<Copy>("consume") {
                dependsOn("stageDelivery")
                from(consumer)
                into("resolved")
            }
            """.trimIndent(),
        )
    } exercise {
        runBuild("consume")
    } verify {
        build.resolve("resolved/api-1.jar").readText().assertIsEqualTo("uniform")
    }

    @Test
    fun `a replacement comparison cannot stage the configured candidate against a different preview`() = setup(object {
        val repository = build.resolve("trial")
        val comparison = build.resolve("comparison.tsv")
    }) {
        build.resolve("settings.gradle.kts").writeText("""rootProject.name = "sample"""")
        build.resolve("previous.tsv").writeText("release-v1\tbase\nexample:api\t1\n")
        comparison.writeText("comparison-v1\tbase\thead\tjvm\nexample:api\tchanged\tfiles jar\n")
        build.resolve("build.gradle.kts").writeText(
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.deliverer") }
            group = "example"
            publishing.publications.create<MavenPublication>("library") { artifactId = "api" }
            deliverer {
                candidateVersion.set("2")
                repository.set(file("trial"))
                selective("base", "head", "jvm", file("previous.tsv"), file("comparison.tsv"))
                mavenPublications()
            }
            tasks.previewDelivery {
                doFirst { file("comparison.tsv").writeText("comparison-v1\tbase\thead\tjvm\nexample:api\tunchanged\n") }
            }
            """.trimIndent(),
        )
    } exercise {
        runner("stageDelivery", "--no-configuration-cache").buildAndFail()
    } verify { result ->
        result.output.contains("Delivery plan changed after configuration").assertIsEqualTo(true)
        repository.exists().assertIsEqualTo(false)
    }

    @TestFactory
    fun `CI and companion inputs resolve the same advanced and retained libraries`() = listOf(
        emptyList(),
        listOf("fingerprint"),
        listOf("tagger"),
        listOf("fingerprint", "tagger"),
    ).map { plugins ->
        dynamicTest(plugins.joinToString().ifEmpty { "CI" }) {
            setup(object {
                val root = build.resolve(plugins.joinToString("-").ifEmpty { "ci" }).apply { mkdirs() }
                val retained = root.resolve("trial/example/cli/1")
                val version = if ("tagger" in plugins) "fromTagger()" else """providers.gradleProperty("next")"""
                val report = if ("fingerprint" in plugins) {
                    """fromFingerprint(file("before.tsv"), file("after.tsv"))"""
                } else {
                    """file("comparison.tsv")"""
                }
            }) {
                retained.mkdirs()
                retained.resolve("cli-1.pom").writeText("<project><modelVersion>4.0.0</modelVersion><groupId>example</groupId><artifactId>cli</artifactId><version>1</version></project>")
                retained.resolve("cli-1.jar").writeText("retained")
                root.resolve("api.jar").writeText("advanced")
                root.resolve("cli.jar").writeText("must not upload")
                root.resolve("previous.tsv").writeText("release-v1\tbase\nexample:api\t1\nexample:bom\t1\nexample:cli\t1\n")
                if ("fingerprint" !in plugins) root.resolve("comparison.tsv").writeText("comparison-v1\tbase\thead\tjvm\nexample:api\tchanged\tfiles jar\nexample:bom\tunchanged\nexample:cli\tunchanged\n")
                if ("fingerprint" in plugins) {
                    root.resolve("before.tsv").writeText(manifest("a"))
                    root.resolve("after.tsv").writeText(manifest("b"))
                }
                root.resolve("settings.gradle.kts").writeText("""rootProject.name = "sample"""")
                root.resolve("build.gradle.kts").writeText(
                    """
                    import com.zegreatrob.tools.publicationDependency
                    plugins {
                        `java-platform`
                        `maven-publish`
                        id("com.zegreatrob.tools.deliverer")
                        ${plugins.joinToString("\n") { "id(\"com.zegreatrob.tools.$it\")" }}
                    }
                    group = "example"
                    listOf("api", "cli").forEach { id ->
                        publishing.publications.create<MavenPublication>(id) {
                            artifactId = id
                            artifact(file(id + ".jar"))
                        }
                    }
                    publishing.publications.create<MavenPublication>("platform") {
                        artifactId = "bom"
                        from(components["javaPlatform"])
                    }
                    deliverer {
                        publication("example:api")
                        publication("example:bom", "example:api", "example:cli")
                        publication("example:cli")
                        candidateVersion.set($version)
                        repository.set(file("trial"))
                        selective("base", "head", "jvm", file("previous.tsv"), $report)
                        mavenPublications()
                    }
                    dependencies.constraints {
                        add("api", project.publicationDependency("example:api"))
                        add("api", project.publicationDependency("example:cli"))
                    }
                    repositories { maven { url = uri("trial") } }
                    val consumer = configurations.create("consumer")
                    dependencies.add("consumer", dependencies.platform("example:bom:2"))
                    dependencies.add("consumer", "example:api")
                    dependencies.add("consumer", "example:cli")
                    tasks.register<Copy>("consume") {
                        dependsOn("stageDelivery")
                        from(consumer)
                        into("resolved")
                    }
                    """.trimIndent(),
                )
            } exercise {
                GradleRunner.create().withProjectDir(root)
                    .withPluginClasspath((plugins + "deliverer").flatMap { System.getProperty("$it.plugins").split(File.pathSeparator) }.distinct().map(::File))
                    .withEnvironment(if ("tagger" in plugins) System.getenv() + ("TAGGER_VERSION" to "2") else System.getenv() - "TAGGER_VERSION")
                    .withArguments("consume", if ("tagger" in plugins) "-Pnext=wrong" else "-Pnext=2", "--offline").build()
            } verify {
                root.resolve("build/deliverer/plan.tsv").readLines()
                    .assertIsEqualTo(listOf("example:api\t2\tADVANCE\tfiles jar", "example:bom\t2\tADVANCE\treferences example:api", "example:cli\t1\tRETAIN\tunchanged"))
                root.resolve("resolved/api-2.jar").readText().assertIsEqualTo("advanced")
                root.resolve("resolved/cli-1.jar").readText().assertIsEqualTo("retained")
                root.resolve("trial/example/cli/2").exists().assertIsEqualTo(false)
            }
        }
    }

    private fun manifest(api: String) = buildString {
        appendLine("publication-fingerprints-v1\t1\tjvm\tcomplete")
        listOf("api", "bom", "cli").forEach { id ->
            listOf("pom", "jar").forEach { role ->
                val digest = if (id == "api" && role == "jar") api else "c"
                appendLine(":tools\t:$id\tmain\texample\t$id\t1\t$role\t\t1\t${digest.repeat(64)}")
            }
        }
    }

    private fun runBuild(vararg tasks: String) = runner(*tasks).build()

    private fun runner(vararg tasks: String) = GradleRunner.create().withProjectDir(build)
        .withPluginClasspath(System.getProperty("deliverer.plugins").split(File.pathSeparator).map(::File))
        .withArguments(*tasks, "--offline")
}
