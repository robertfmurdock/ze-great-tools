package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class PublicationAuditFunctionalTest : FingerprintFunctionalTestBase() {
    private val audit = arrayOf("--dry-run", "--no-configuration-cache", "-I", "build/publication-audit.gradle", "-PfingerprintRepository=releases")

    @Test
    fun `an omitted included project is missing even with a complete marker inventory`() = setup(object {}) {
        composite("marker")
    } exercise {
        gradle(testProjectDir, ":preparePublicationAudit", "-Pversion=1")
        gradle(testProjectDir, ":lib:publish", "-Pversion=1", *audit, expectFailure = true)
    } verify { result ->
        result.output.lines().filter { it.startsWith("Missing ") }.sorted().assertIsEqualTo(
            listOf("jar:executable", "module", "pom").map { "Missing :lib :platform bom example:platform:1 $it" },
            result.output,
        )
    }

    @Test
    fun `selecting only bom clears the extra disabled owner at the same coordinate`() = setup(object {}) {
        composite("marker,platform", "bom,disabled")
    } exercise {
        gradle(testProjectDir, ":preparePublicationAudit", "-Pversion=1")
        val collision = gradle(testProjectDir, ":lib:publish", "-Pversion=1", *audit, expectFailure = true)
        composite("marker,platform", "bom")
        gradle(testProjectDir, ":preparePublicationAudit", "-Pversion=1")
        val corrected = gradle(testProjectDir, ":lib:publish", "-Pversion=1", *audit)
        collision.output to corrected.output
    } verify { (collision, corrected) ->
        collision.lines().filter { it.startsWith("Extra ") || it.startsWith("Ambiguous ") }.assertIsEqualTo(
            listOf(
                "Extra :lib :platform disabled example:platform:1 pom",
                "Ambiguous example:platform:1 owners: :lib :platform bom, :lib :platform disabled",
            ),
            collision,
        )
        corrected.contains("Verified releases coverage: 2 publications, 4 files").assertIsEqualTo(true, corrected)
    }

    @Test
    fun `a missing executable fails even when both owners and descriptors match`() = setup(object {
        val inventory = fileUnderProject("build/publication-fingerprints.tsv")
    }) {
        composite("marker,platform")
        gradle(testProjectDir, ":preparePublicationAudit", "-Pversion=1")
        inventory.writeText(inventory.readLines().filterNot { "\tjar\texecutable\t" in it }.joinToString("\n"))
    } exercise {
        gradle(testProjectDir, ":lib:publish", "-Pversion=1", *audit, expectFailure = true)
    } verify { result ->
        result.output.lines().filter { it.startsWith("Missing ") }.assertIsEqualTo(
            listOf("Missing :lib :platform bom example:platform:1 jar:executable"),
            result.output,
        )
    }

    @Test
    fun `a release paused when the graph is ready cannot verify a matching inventory`() = setup(object {}) {
        writeProject(
            "sample",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            publishing {
                publications.create<MavenPublication>("marker")
                repositories.maven { name = "releases"; url = uri("repo") }
            }
            gradle.taskGraph.whenReady {
                allTasks.filterIsInstance<PublishToMavenRepository>().forEach { it.enabled = false }
            }
            """,
        )
        gradle(testProjectDir, ":preparePublicationAudit", "-Pversion=1")
    } exercise {
        gradle(testProjectDir, ":publish", "-Pversion=1", *audit, expectFailure = true)
    } verify { result ->
        result.output.contains("Coverage unavailable: no enabled Maven publications for releases").assertIsEqualTo(true, result.output)
    }

    private fun composite(projects: String, names: String = "bom") {
        writeProject(
            "sample",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { includedBuilds.add("lib") }
            """,
        )
        settingsFile.appendText("\nincludeBuild(\"lib\")")
        writeProjectFile("lib/settings.gradle.kts", """rootProject.name = "lib"; include("marker", "platform")""")
        writeProjectFile(
            "lib/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.register("publish") { dependsOn(":marker:publish", ":platform:publish") }
            fingerprintConfig { publicationProjects.set("$projects".split(",").toSet()) }
            subprojects {
                group = "example"
                apply(plugin = "maven-publish")
                configure<PublishingExtension> { repositories.maven { name = "releases"; url = uri("repo") } }
            }
            """,
        )
        writeProjectFile(
            "lib/marker/build.gradle.kts",
            """
            plugins { `maven-publish` }
            publishing.publications.create<MavenPublication>("marker")
            """,
        )
        writeProjectFile(
            "lib/platform/build.gradle.kts",
            """
            plugins { `java-platform`; `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { publicationNames.set("$names".split(",").toSet()) }
            publishing.publications {
                create<MavenPublication>("bom") {
                    from(components["javaPlatform"])
                    artifact(file("app.jar")) { classifier = "executable" }
                }
                create<MavenPublication>("disabled")
            }
            tasks.withType<PublishToMavenRepository>().configureEach { enabled = publication.name == "bom" }
            """,
        )
        writeProjectFile("lib/platform/app.jar", "app")
    }
}
