package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat

class PublicationFingerprintFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `publication selection after task realization is independent of tracked project inputs`() = setup(object {
        val manifest = fileUnderProject("build/publication-fingerprints.tsv")
    }) {
        writeProject(
            "sample",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.generatePublicationFingerprints.get()
            fingerprintConfig {
                includedProjects.set(setOf("api"))
                providers.gradleProperty("inventory").orNull?.let {
                    publicationProjects.set(if (it == "all") emptySet() else setOf(it))
                }
            }
            """,
        )
        settingsFile.appendText("\ninclude(\"api\", \"other\")")
        listOf("api", "other").forEach { name ->
            writeProjectFile(
                "$name/build.gradle.kts",
                """
                plugins { java; `maven-publish` }
                group = "example"
                publishing.publications.create<MavenPublication>("alias")
                """,
            )
            writeProjectFile("$name/src/main/resources/input.txt", name)
        }
    } exercise {
        val default = inventory()
        val other = inventory("-Pinventory=other")
        val all = inventory("-Pinventory=all")
        manifest.delete()
        val reused = inventory("-Pinventory=all")
        listOf(default, other, all, reused)
    } verify { (default, other, all, reused) ->
        default.publishers.assertIsEqualTo(listOf(":api"))
        other.publishers.assertIsEqualTo(listOf(":other"))
        all.publishers.assertIsEqualTo(listOf(":api", ":other"))
        reused.output.contains("Configuration cache entry reused").assertIsEqualTo(true, reused.output)
        reused.publishers.assertIsEqualTo(all.publishers)
        default.projects.filter { it.endsWith("\tproject") }.assertIsEqualTo(listOf("sample\t:\tproject", "sample\t:api\tproject"))
        listOf(other, all, reused).forEach {
            it.aggregate.assertIsEqualTo(default.aggregate)
            it.projects.assertIsEqualTo(default.projects)
        }
    }

    private data class Inventory(val publishers: List<String>, val aggregate: String, val projects: List<String>, val output: String)

    private fun inventory(vararg selection: String): Inventory {
        val result = gradle(testProjectDir, ":generatePublicationFingerprints", ":aggregateFingerprints", "--configuration-cache", *selection)
        return Inventory(
            fileUnderProject("build/publication-fingerprints.tsv").readLines().drop(1).map { it.split('\t')[1] },
            aggregateFingerprintFile(testProjectDir).readText(),
            fileUnderProject("build/project-fingerprints.tsv").readLines(),
            result.output,
        )
    }

    @Test
    fun `a missing declared artifact fails collection even when its role is unique`() = setup(object {
        val manifest = fileUnderProject("build/publication-fingerprints.tsv")
    }) {
        writeProject(
            "sample",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            publishing.publications.create<MavenPublication>("bundle") {
                artifact(file("missing.zip"))
            }
            """,
        )
    } exercise {
        gradle(testProjectDir, "generatePublicationFingerprints", expectFailure = true)
    } verify { result ->
        result.output.contains("missing.zip").assertIsEqualTo(true, result.output)
        manifest.exists().assertIsEqualTo(false)
    }

    @Test
    fun `a duplicate role cannot hide a missing artifact behind a complete inventory`() = setup(object {
        val manifest = fileUnderProject("build/publication-fingerprints.tsv")
    }) {
        writeProjectFile("present.zip", "present")
        writeProject(
            "sample",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            publishing.publications.create<MavenPublication>("bundle") {
                artifact(file("missing.zip"))
                artifact(file("present.zip"))
            }
            """,
        )
    } exercise {
        gradle(testProjectDir, "generatePublicationFingerprints", expectFailure = true)
    } verify { result ->
        result.output.contains("Duplicate publication file role").assertIsEqualTo(true, result.output)
        manifest.exists().assertIsEqualTo(false)
    }

    @Test
    fun `early task realization respects later included build and subproject selections`() = setup(object {
        val app = projectDir("app")
        val lib = projectDir("lib")
    }) {
        writeSettings(app, "app", "lib")
        writeSettings(lib, "lib")
        lib.resolve("settings.gradle.kts").appendText("\ninclude(\"api\", \"other\")")
        writeProjectFile(
            "app/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.all { }
            fingerprintConfig { includedBuilds.add("lib") }
            """,
        )
        writeProjectFile(
            "lib/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.all { }
            fingerprintConfig { includedProjects.add("api") }
            """,
        )
        val publisher = """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            publishing.publications.create<MavenPublication>("alias")
            """
        writeProjectFile("lib/api/build.gradle.kts", publisher)
        writeProjectFile("lib/other/build.gradle.kts", publisher)
    } exercise {
        gradle(app, "generatePublicationFingerprints", "--isolated-projects", "-Pversion=3")
    } verify {
        app.resolve("build/publication-fingerprints.tsv").readLines().assertIsEqualTo(
            listOf(
                "publication-fingerprints-v1\t3\tdefault\tcomplete",
                ":lib\t:api\talias\texample\tapi\t3\tpom\t" + evidence("lib/api/build/publications/alias/pom-default.xml"),
            ),
        )
    }

    @Test
    fun `early task realization preserves later Java and POM-only publications`() = setup(object {
        val manifest = fileUnderProject("build/publication-fingerprints.tsv")
    }) {
        writeProjectFile("src/main/java/Sample.java", "public class Sample {}")
        writeProject(
            "sample",
            """
            plugins { java; `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            tasks.all { }
            group = "org.example"
            version = "1"
            java { withSourcesJar() }
            publishing.publications {
                create<MavenPublication>("main") { from(components["java"]) }
                create<MavenPublication>("alias") { artifactId = "other"; version = "2" }
            }
            tasks.generatePublicationFingerprints { targetSelection.set("jvm") }
            """,
        )
    } exercise {
        cachedFingerprint(false, task = ":generatePublicationFingerprints", output = manifest)
    } verify { result ->
        result.assertReused()
        val binary = evidence("build/libs/sample-1.jar")
        val sources = evidence("build/libs/sample-1-sources.jar")
        binary.assertIsNotEqualTo(sources)
        manifest.readLines().assertIsEqualTo(
            listOf(
                "publication-fingerprints-v1\t1\tjvm\tcomplete",
                "sample\t:\talias\torg.example\tother\t2\tpom\t" + evidence("build/publications/alias/pom-default.xml"),
                "sample\t:\tmain\torg.example\tsample\t1\tjar\t" + binary,
                "sample\t:\tmain\torg.example\tsample\t1\tjar\tsources" + sources,
                "sample\t:\tmain\torg.example\tsample\t1\tmodule\t" + evidence("build/publications/main/module.json"),
                "sample\t:\tmain\torg.example\tsample\t1\tpom\t" + evidence("build/publications/main/pom-default.xml"),
            ),
        )
    }

    private fun evidence(path: String): String {
        val bytes = File(testProjectDir, path).readBytes()
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return "\t${bytes.size}\t${HexFormat.of().formatHex(digest)}"
    }
}
