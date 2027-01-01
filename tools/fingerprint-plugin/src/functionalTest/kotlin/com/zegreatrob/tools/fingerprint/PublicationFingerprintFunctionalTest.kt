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
    fun `the default includes an empty Maven inventory and clearing it skips generation`() = setup(object {
        val args = arrayOf(":aggregateFingerprints", "-Pversion=1")
        val digest = aggregateFingerprintFile(testProjectDir)
    }) {
        writeProject(
            "sample",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.aggregateFingerprints {
                if (providers.gradleProperty("clear").isPresent) publicationManifest.unsetConvention()
                if (providers.gradleProperty("include").isPresent) {
                    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
                }
            }
            """,
        )
    } exercise {
        val defaultRun = gradle(testProjectDir, *args)
        val defaultDigest = digest.readText()
        val cleared = gradle(testProjectDir, *args, "-Pclear")
        val clearedDigest = digest.readText()
        gradle(testProjectDir, *args, "-Pinclude")
        object {
            val included = defaultRun.task(":generatePublicationFingerprints")
            val productionOnly = cleared
            val original = defaultDigest
            val withoutMaven = clearedDigest
        }
    } verify { result ->
        result.included.assertIsNotEqualTo(null)
        result.productionOnly.task(":indexPublicationFiles").assertIsEqualTo(null)
        result.productionOnly.task(":generatePublicationFingerprints").assertIsEqualTo(null)
        result.withoutMaven.assertIsNotEqualTo(result.original)
        fileUnderProject("build/publication-fingerprints.tsv").readLines()
            .assertIsEqualTo(listOf("publication-fingerprints-v1\t1\tdefault\tcomplete"))
        digest.readText().assertIsEqualTo(result.original)
    }

    @Test
    fun `a BOM outside production changes the digest without scheduling disabled publications`() = setup(object {
        val manifest = fileUnderProject("build/publication-fingerprints.tsv")
        val projects = fileUnderProject("build/project-fingerprints.tsv")
        val comparison = fileUnderProject("build/publication-comparison.tsv")
        val args = arrayOf("--isolated-projects", "-Pversion=1")
        val compare = arrayOf(":comparePublicationFingerprints", "--baseline=build/publication-fingerprints.tsv")
    }) {
        writeProject(
            "sample",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            publishing.publications.create<MavenPublication>("other")
            fingerprintConfig {
                includedProjects.set(setOf("api"))
            }
            """,
        )
        settingsFile.appendText("\ninclude(\"api\", \"platform\")")
        writeProjectFile("api/build.gradle.kts", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        writeProjectFile(
            "platform/build.gradle.kts",
            """
            plugins { `java-platform`; `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            tasks.indexPublicationFiles.get()
            if (providers.gradleProperty("selectBom").isPresent) fingerprintConfig { publicationNames.add("bom") }
            dependencies { constraints { api("example:api:" + providers.gradleProperty("constraint").getOrElse("1")) } }
            publishing.publications {
                create<MavenPublication>("bom") { from(components["javaPlatform"]) }
                create<MavenPublication>("kotlinMultiplatform")
                create<MavenPublication>("js") { artifactId = "platform-js" }
            }
            tasks.withType<AbstractPublishToMaven>().configureEach { enabled = publication.name == "bom" }
            """,
        )
    } exercise {
        gradle(testProjectDir, *compare, *args)
        val ambiguous = comparison.readLines()
        val all = manifest.readLines()
        val selected = gradle(testProjectDir, *compare, ":aggregateFingerprints", "-PselectBom", *args)
        val before = manifest.readLines()
        val production = projects.readLines()
        val digest = aggregateFingerprintFile(testProjectDir).readText()
        gradle(testProjectDir, ":aggregateFingerprints", "-PselectBom", "-Pconstraint=2", *args)
        object {
            val originalComparison = ambiguous
            val unfiltered = all.drop(1)
            val producers = selected.tasks.map { it.path }.filter { it.startsWith(":platform:generate") }.sorted()
            val filtered = before.drop(1)
            val originalProjects = production
            val originalDigest = digest
        }
    } verify { result ->
        result.originalComparison.assertIsEqualTo(
            listOf("publication-comparison-v1\tunavailable\tambiguous baseline coordinate example:platform"),
        )
        result.unfiltered.map { it.split('\t')[2] }.assertIsEqualTo(listOf("other", "bom", "bom", "js", "kotlinMultiplatform"))
        result.producers.assertIsEqualTo(listOf(":platform:generateMetadataFileForBomPublication", ":platform:generatePomFileForBomPublication"))
        result.filtered.assertIsEqualTo(result.unfiltered.filter { it.split('\t')[2] in setOf("other", "bom") })
        result.originalProjects.filter { it.endsWith("\tproject") }
            .assertIsEqualTo(listOf("sample\t:\tproject", "sample\t:api\tproject"))
        projects.readLines().assertIsEqualTo(result.originalProjects)
        comparison.readLines().assertIsEqualTo(
            listOf("publication-comparison-v1\tcomplete", "example\tplatform\t1\tunchanged", "example\tsample\t1\tunchanged"),
        )
        manifest.readLines().drop(1).assertIsNotEqualTo(result.filtered)
        aggregateFingerprintFile(testProjectDir).readText().assertIsNotEqualTo(result.originalDigest)
    }

    @Test
    fun `an unknown publication fails indexing even alongside a valid name`() = setup(object {}) {
        writeProject("sample", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        settingsFile.appendText("\ninclude(\"api\")")
        writeProjectFile(
            "api/build.gradle.kts",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            publishing.publications.create<MavenPublication>("main")
            fingerprintConfig { publicationNames.set(setOf("main", "bmo")) }
            """,
        )
    } exercise {
        gradle(testProjectDir, ":generatePublicationFingerprints", expectFailure = true)
    } verify { result ->
        result.output.contains("Unknown Maven publication 'bmo' in project :api").assertIsEqualTo(true, result.output)
    }

    @Test
    fun `publication selection after task realization is independent of tracked project inputs`() = setup(object {
        val manifest = fileUnderProject("build/publication-fingerprints.tsv")
    }) {
        writeProject(
            "sample",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.generatePublicationFingerprints.get()
            tasks.aggregateFingerprints { publicationManifest.unsetConvention() }
            fingerprintConfig {
                includedProjects.set(setOf("api"))
                providers.gradleProperty("inventory").orNull?.let {
                    when (it) {
                        "all" -> publicationProjects.set(emptySet())
                        "production" -> publicationProjects.set(includedProjects)
                        else -> publicationProjects.set(setOf(it))
                    }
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
        val production = inventory("-Pinventory=production")
        val other = inventory("-Pinventory=other")
        val all = inventory("-Pinventory=all")
        manifest.delete()
        val reused = inventory("-Pinventory=all")
        listOf(default, production, other, all, reused)
    } verify { (default, production, other, all, reused) ->
        default.publishers.assertIsEqualTo(all.publishers)
        production.publishers.assertIsEqualTo(listOf(":api"))
        other.publishers.assertIsEqualTo(listOf(":other"))
        all.publishers.assertIsEqualTo(listOf(":api", ":other"))
        reused.output.contains("Configuration cache entry reused").assertIsEqualTo(true, reused.output)
        reused.publishers.assertIsEqualTo(all.publishers)
        default.projects.filter { it.endsWith("\tproject") }.assertIsEqualTo(listOf("sample\t:\tproject", "sample\t:api\tproject"))
        listOf(production, other, all, reused).forEach {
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
    fun `after early task realization a selected included POM changes the digest but not the project report`() = setup(object {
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
            tasks.aggregateFingerprints {
                publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
            }
            """,
        )
        writeProjectFile(
            "lib/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.all { }
            fingerprintConfig {
                includedProjects.add("api")
                publicationProjects.set(includedProjects)
            }
            """,
        )
        val publisher = """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            publishing.publications.create<MavenPublication>("alias")
            """
        writeProjectFile(
            "lib/api/build.gradle.kts",
            publisher + """
            fingerprintConfig { publicationNames.add("alias") }
            publishing.publications.create<MavenPublication>("disabled")
            publishing.publications.named<MavenPublication>("alias") {
                pom.description.set(providers.gradleProperty("pomText").orElse("one"))
            }
            """,
        )
        writeProjectFile("lib/other/build.gradle.kts", publisher)
    } exercise {
        val args = arrayOf(":aggregateFingerprints", "--isolated-projects", "-Pversion=3")
        gradle(app, *args)
        val digest = aggregateFingerprintFile(app).readText()
        val projects = app.resolve("build/project-fingerprints.tsv").readLines()
        gradle(app, *args, "-PpomText=two")
        digest to projects
    } verify { (digest, projects) ->
        projects.filter { it.startsWith(":lib\t") }.assertIsEqualTo(listOf(":lib\t:\tproject", ":lib\t:api\tproject"))
        app.resolve("build/project-fingerprints.tsv").readLines().assertIsEqualTo(projects)
        aggregateFingerprintFile(app).readText().assertIsNotEqualTo(digest)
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
