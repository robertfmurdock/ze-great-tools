package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.BuildResult
import org.junit.jupiter.api.Test

class SelectivePublicationFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `missing candidate invalidates both outputs before the planner runs`() = setup(object {
        val outputs = listOf("plan.tsv", "release.record").map { fileUnderProject("build/selective/$it") }
    }) {
        planLibraryUpdates()
        check(outputs.all { it.isFile })
    } exercise {
        runRoot("planSelectivePublication", failure = true)
    } verify { failure ->
        failure.output.contains("candidate").assertIsEqualTo(true, failure.output)
        outputs.filter { it.exists() }.assertIsEqualTo(emptyList())
    }

    private data class Replay(val staged: BuildResult, val replay: BuildResult, val consumer: BuildResult, val original: List<String>)

    @Test
    fun `cross-build BOM constrains advanced and retained plugins and stages only once`() = setup(object {
        val stage = arrayOf(":libraries:stageSelectivePublication", ":clients:stageSelectivePublication", "-Pstage")
    }) {
        settingsFile.writeText("includeBuild(\"libraries\")\nincludeBuild(\"clients\")")
        publishingLibraries()
        publishingBuild("clients", "client")
        writeProjectFile(
            "clients/client/build.gradle.kts",
            """
            import com.zegreatrob.tools.publicationDependency
            plugins { `java-platform`; `maven-publish` }
            publishing { publications.create<MavenPublication>("main") { from(components["javaPlatform"]) } }
            dependencies {
                constraints {
                    api(publicationDependency("sample:lib"))
                    api(publicationDependency("sample:other"))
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
            dependencies {
                implementation platform('sample:client:2')
                implementation 'sample:lib'
                implementation 'sample:other'
            }
            """,
        )
        runRoot(
            ":libraries:generatePublicationFingerprints",
            ":clients:generatePublicationFingerprints",
            ":libraries:lib:publish",
            ":clients:client:publish",
            ":libraries:other:publish",
        )
        for (build in listOf("libraries", "clients")) {
            fileUnderProject("$build/build/publication-fingerprints.tsv").copyTo(fileUnderProject("previous/$build.tsv"))
        }
        writeProjectFile("libraries/lib/src/main/resources/content", "changed")
        writeBuild(
            """
            import com.zegreatrob.tools.planSelectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            val uniform = providers.gradleProperty("uniform").orNull
            val baseline = file(if (uniform == null) "previous.record" else "previous")
            planSelectivePublication(listOf("libraries", "clients"), baseline, file("repo"), uniformVersion = uniform)
            """,
        )
    } exercise {
        runRoot("planSelectivePublication", "--candidate=2", "-Puniform=1")
        val staged = runRoot(*stage)
        val original = fileUnderProject("build/selective/plan.tsv").readLines()
        fileUnderProject("build/selective/release.record").copyTo(fileUnderProject("previous.record"))
        check(fileUnderProject("build/selective").deleteRecursively())
        check(fileUnderProject("previous").deleteRecursively())
        runRoot("planSelectivePublication", "--candidate=3")
        val replay = runRoot(*stage)
        val consumer = consumerClasspath()
        Replay(staged, replay, consumer, original)
    } verify { (staged, replay, consumer, original) ->
        consumer.output.lines().filter { "sample:" in it && " -> " in it }.map { it.substringAfter("sample:") }
            .assertIsEqualTo(listOf("lib -> 2", "other -> 1"))
        staged.tasks.map { it.path }.filter { "ToSelectiveRepository" in it }.sorted()
            .assertIsEqualTo(listOf(":clients:client:publishMainPublicationToSelectiveRepository", ":libraries:lib:publishPluginMavenPublicationToSelectiveRepository"))
        fileUnderProject("repo/sample/client/2/client-2.pom").readLines().map { it.trim() }
            .filter { it.startsWith("<version>") || it.startsWith("<artifactId>") }
            .assertIsEqualTo(
                listOf(
                    "<artifactId>client</artifactId>",
                    "<version>2</version>",
                    "<artifactId>lib</artifactId>",
                    "<version>2</version>",
                    "<artifactId>other</artifactId>",
                    "<version>1</version>",
                ),
            )
        original.drop(1).map { it.split('\t').take(4) }.sortedBy { it.first() }
            .assertIsEqualTo(
                listOf(
                    listOf("sample:client", "2", "advance", "references sample:lib"),
                    listOf("sample:lib", "2", "advance", "files jar, module"),
                    listOf("sample:other", "1", "retain", "unchanged"),
                ),
            )
        replay.tasks.filter { "ToSelectiveRepository" in it.path }.size.assertIsEqualTo(0)
        fileUnderProject("build/selective/plan.tsv").readLines().drop(1).map { it.split('\t').take(3) }.sortedBy { it.first() }
            .assertIsEqualTo(
                listOf(
                    listOf("sample:client", "2", "retain"),
                    listOf("sample:lib", "2", "retain"),
                    listOf("sample:other", "1", "retain"),
                ),
            )
    }

    @Test
    fun `retry reports a same-size jar replacement and changed producer bytes without overwriting either jar`() = setup(object {
        val stage = arrayOf(":libraries:stageSelectivePublication", "-Pstage")
        val replaced = testProjectDir.resolve("repo/sample/lib/2/lib-2.jar")
        val rebuilt = testProjectDir.resolve("repo/sample/other/2/other-2.jar")
    }) {
        planLibraryUpdates()
        runRoot(*stage)
        replaced.writeBytes(replaced.readBytes().apply { this[0] = (first() + 1).toByte() })
        writeProjectFile("libraries/other/src/main/resources/content", "another")
    } exercise {
        val before = listOf(replaced, rebuilt).associateWith { it.readBytes() }
        before to runRoot(*stage, "--continue", failure = true)
    } verify { (before, failure) ->
        failure.output.contains("Conflicting staged publication sample:lib:2")
            .assertIsEqualTo(true, failure.output)
        failure.output.contains("Conflicting staged publication sample:other:2")
            .assertIsEqualTo(true, failure.output)
        before.forEach { (jar, bytes) ->
            jar.readBytes().contentEquals(bytes).assertIsEqualTo(true, jar.path)
        }
    }

    private fun publishingLibraries() {
        publishingBuild("libraries", "lib", "other")
        for (name in listOf("lib", "other")) {
            writeProjectFile("libraries/$name/build.gradle.kts", "plugins { `java-gradle-plugin`; `maven-publish` }")
        }
    }

    private fun planLibraryUpdates() {
        settingsFile.writeText("includeBuild(\"libraries\")")
        publishingLibraries()
        runRoot(":libraries:generatePublicationFingerprints")
        fileUnderProject("libraries/build/publication-fingerprints.tsv").copyTo(fileUnderProject("previous/libraries.tsv"))
        for (name in listOf("lib", "other")) {
            writeProjectFile("libraries/$name/src/main/resources/content", "changed")
        }
        writeBuild(
            """
            import com.zegreatrob.tools.planSelectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            planSelectivePublication(listOf("libraries"), file("previous"), file("repo"), uniformVersion = "1")
            """,
        )
        runRoot("planSelectivePublication", "--candidate=2")
    }

    private fun publishingBuild(build: String, vararg projects: String) {
        val names = projects.joinToString { "\"$it\"" }
        writeProjectFile("$build/settings.gradle.kts", "include($names)")
        writeProjectFile(
            "$build/build.gradle.kts",
            """
            import com.zegreatrob.tools.stageSelectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            version = "1"
            subprojects {
                group = "sample"
                version = rootProject.version
                pluginManager.withPlugin("maven-publish") {
                    extensions.configure<PublishingExtension> { repositories.maven { name = "Initial"; url = uri("../../repo") } }
                }
            }
            fingerprintConfig { publicationProjects.set(setOf($names)) }
            if (providers.gradleProperty("stage").isPresent) {
                stageSelectivePublication(file("../build/selective"), file("../repo"))
            }
            """,
        )
        projects.forEach { projectDir("$build/$it") }
    }
}
