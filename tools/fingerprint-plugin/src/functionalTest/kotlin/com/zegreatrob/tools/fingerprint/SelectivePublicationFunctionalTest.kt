package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class SelectivePublicationFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `cross-build BOM constrains advanced and retained plugins and stages only once`() = setup(object {
        val stage = arrayOf(":libraries:stageSelectivePublication", ":clients:stageSelectivePublication", "-Pstage")
    }) {
        settingsFile.writeText("includeBuild(\"libraries\")\nincludeBuild(\"clients\")")
        publishingBuild("libraries", "lib", "other")
        for (plugin in listOf("lib", "other")) {
            writeProjectFile("libraries/$plugin/build.gradle.kts", "plugins { `java-gradle-plugin`; `maven-publish` }")
        }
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
            planSelectivePublication(listOf("libraries", "clients"), file("previous"), file("repo"), uniformVersion = providers.gradleProperty("uniform").orNull)
            """,
        )
    } exercise {
        runRoot("planSelectivePublication", "--candidate=2", "-Puniform=1")
        val staged = runRoot(*stage)
        fileUnderProject("build/selective").copyRecursively(fileUnderProject("previous"), overwrite = true)
        runRoot("planSelectivePublication", "--candidate=3")
        val replay = runRoot(*stage)
        val consumer = consumerClasspath()
        Triple(staged, replay, consumer)
    } verify { (staged, replay, consumer) ->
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
        fileUnderProject("previous/plan.tsv").readLines().drop(1).map { it.split('\t').take(4) }.sortedBy { it.first() }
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
    fun `retry refuses a same-size replacement of the staged jar`() = setup(object {
        val jar = testProjectDir.resolve("repo/sample/lib/2/lib-2.jar")
    }) {
        stageLibrary()
    } exercise {
        val replacement = jar.readBytes().apply { this[0] = (first() + 1).toByte() }
        jar.writeBytes(replacement)
        replacement to runRoot(":libraries:stageSelectivePublication", "-Pstage", failure = true)
    } verify { (replacement, failure) ->
        failure.output.contains("Conflicting staged publication sample:lib:2")
            .assertIsEqualTo(true, failure.output)
        jar.readBytes().contentEquals(replacement).assertIsEqualTo(true)
    }

    @Test
    fun `retry refuses changed producer bytes even when the staged jar is intact`() = setup(object {
        val jar = testProjectDir.resolve("repo/sample/lib/2/lib-2.jar")
    }) {
        stageLibrary()
        writeProjectFile("libraries/lib/src/main/resources/content", "another")
    } exercise {
        val original = jar.readBytes()
        original to runRoot(":libraries:stageSelectivePublication", "-Pstage", failure = true)
    } verify { (original, failure) ->
        failure.output.contains("Conflicting staged publication sample:lib:2")
            .assertIsEqualTo(true, failure.output)
        jar.readBytes().contentEquals(original).assertIsEqualTo(true)
    }

    private fun stageLibrary() {
        settingsFile.writeText("includeBuild(\"libraries\")")
        publishingBuild("libraries", "lib")
        writeProjectFile("libraries/lib/build.gradle.kts", "plugins { `java-gradle-plugin`; `maven-publish` }")
        runRoot(":libraries:generatePublicationFingerprints", ":libraries:lib:publish")
        fileUnderProject("libraries/build/publication-fingerprints.tsv").copyTo(fileUnderProject("previous/libraries.tsv"))
        writeProjectFile("libraries/lib/src/main/resources/content", "changed")
        writeBuild(
            """
            import com.zegreatrob.tools.planSelectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            planSelectivePublication(listOf("libraries"), file("previous"), file("repo"), uniformVersion = "1")
            """,
        )
        runRoot("planSelectivePublication", "--candidate=2")
        runRoot(":libraries:stageSelectivePublication", "-Pstage")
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
