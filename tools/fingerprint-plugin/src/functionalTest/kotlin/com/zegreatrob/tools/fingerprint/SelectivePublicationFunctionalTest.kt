package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class SelectivePublicationFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `stage a changed library and its client in another build once while retaining an independent library`() = setup(object {
        val stage = arrayOf(":libraries:stageSelectivePublication", ":clients:stageSelectivePublication", "-Pstage")
    }) {
        settingsFile.writeText("includeBuild(\"libraries\")\nincludeBuild(\"clients\")")
        publishingBuild("libraries", "lib", "other")
        publishingBuild("clients", "client")
        fileUnderProject("clients/client/build.gradle.kts").appendText(
            "\ndependencies { implementation(\"sample:lib:\" + rootProject.extra[\"libraryVersion\"]) }",
        )
        gradle(
            arguments = arrayOf(
                ":libraries:generatePublicationFingerprints",
                ":clients:generatePublicationFingerprints",
                ":libraries:lib:publish",
                ":clients:client:publish",
                ":libraries:other:publish",
            ),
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
        gradle(arguments = arrayOf("planSelectivePublication", "--candidate=2", "-Puniform=1"))
        val staged = gradle(arguments = stage)
        fileUnderProject("build/selective").copyRecursively(fileUnderProject("previous"), overwrite = true)
        gradle(arguments = arrayOf("planSelectivePublication", "--candidate=3"))
        staged to gradle(arguments = stage)
    } verify { (staged, replay) ->
        staged.tasks.map { it.path }.filter { "ToSelectiveRepository" in it }.sorted()
            .assertIsEqualTo(listOf(":clients:client:publishMainPublicationToSelectiveRepository", ":libraries:lib:publishMainPublicationToSelectiveRepository"))
        fileUnderProject("repo/sample/client/2/client-2.pom").readLines().map { it.trim() }.filter { it.startsWith("<version>") }
            .assertIsEqualTo(listOf("<version>2</version>", "<version>2</version>"))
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

    private fun publishingBuild(build: String, vararg projects: String) {
        val names = projects.joinToString { "\"$it\"" }
        writeProjectFile("$build/settings.gradle.kts", "include($names)")
        writeProjectFile(
            "$build/build.gradle.kts",
            """
            import com.zegreatrob.tools.stageSelectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            version = "1"
            subprojects { version = rootProject.version }
            fingerprintConfig { publicationProjects.set(setOf($names)) }
            val assignments = if (providers.gradleProperty("stage").isPresent)
                stageSelectivePublication(file("../build/selective"), file("../repo"))
            else null
            extra["libraryVersion"] = assignments?.getValue("sample:lib") ?: version.toString()
            """,
        )
        projects.forEach {
            writeProjectFile(
                "$build/$it/build.gradle.kts",
                """
                plugins { java; `maven-publish` }
                group = "sample"
                publishing {
                    repositories.maven { name = "Initial"; url = uri("../../repo") }
                    publications.create<MavenPublication>("main") { from(components["java"]) }
                }
                """,
            )
        }
    }
}
