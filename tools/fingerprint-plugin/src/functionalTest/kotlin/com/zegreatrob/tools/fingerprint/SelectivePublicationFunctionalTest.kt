package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class SelectivePublicationFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `stage a changed library and its client once while retaining an independent library`() = setup(object {
        val projects = listOf("lib", "client", "other")
    }) {
        settingsFile.writeText("""includeBuild("producer")""")
        writeProjectFile("producer/settings.gradle.kts", """include("lib", "client", "other")""")
        writeProjectFile(
            "producer/build.gradle.kts",
            """
            import com.zegreatrob.tools.stageSelectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            if (providers.gradleProperty("stage").isPresent) {
                stageSelectivePublication(file("../build/selective"), file("../repo"))
            }
            version = "1"
            fingerprintConfig { publicationProjects.set(setOf("lib", "client", "other")) }
            """,
        )
        projects.forEach {
            writeProjectFile(
                "producer/$it/build.gradle.kts",
                """
                plugins { java; `maven-publish` }
                group = "sample"
                if (version == "unspecified") version = rootProject.version
                publishing {
                    repositories.maven { name = "Initial"; url = uri("../../repo") }
                    publications.create<MavenPublication>("main") { from(components["java"]) }
                }
                """,
            )
        }
        fileUnderProject("producer/client/build.gradle.kts").appendText("\ndependencies { implementation(project(\":lib\")) }")
        gradle(arguments = arrayOf(":producer:generatePublicationFingerprints", ":producer:lib:publish", ":producer:client:publish", ":producer:other:publish"))
        fileUnderProject("producer/build/publication-fingerprints.tsv").copyTo(fileUnderProject("previous/producer.tsv"))
        writeProjectFile("producer/lib/src/main/resources/content", "changed")
        writeBuild(
            """
            import com.zegreatrob.tools.planSelectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            planSelectivePublication(listOf("producer"), file("previous"), file("repo"), uniformVersion = providers.gradleProperty("uniform").orNull)
            """,
        )
    } exercise {
        gradle(arguments = arrayOf("planSelectivePublication", "--candidate=2", "-Puniform=1"))
        val staged = gradle(arguments = arrayOf(":producer:stageSelectivePublication", "-Pstage"))
        fileUnderProject("build/selective").copyRecursively(fileUnderProject("previous"), overwrite = true)
        gradle(arguments = arrayOf("planSelectivePublication", "--candidate=3"))
        staged to gradle(arguments = arrayOf(":producer:stageSelectivePublication", "-Pstage"))
    } verify { (staged, replay) ->
        staged.tasks.map { it.path }.filter { "ToSelectiveRepository" in it }.sorted()
            .assertIsEqualTo(listOf(":producer:client:publishMainPublicationToSelectiveRepository", ":producer:lib:publishMainPublicationToSelectiveRepository"))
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
}
