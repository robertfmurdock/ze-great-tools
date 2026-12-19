package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat

class PublicationFingerprintFunctionalTest : FingerprintFunctionalTestBase() {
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
    fun `included build contributes its publishing subproject without inventing root publications`() = setup(object {
        val app = projectDir("app")
        val lib = projectDir("lib")
    }) {
        writeSettings(app, "app", "lib")
        writeSettings(lib, "lib")
        lib.resolve("settings.gradle.kts").appendText("\ninclude(\"api\")")
        writeProjectFile(
            "app/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { includedBuilds.add("lib") }
            """,
        )
        writeProjectFile("lib/build.gradle.kts", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        writeProjectFile(
            "lib/api/build.gradle.kts",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            publishing.publications.create<MavenPublication>("alias")
            """,
        )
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
    fun `two publications retain distinct coordinates and only the Java component has artifacts and module metadata`() = setup(object {
        val manifest = fileUnderProject("build/publication-fingerprints.tsv")
    }) {
        writeProject(
            "sample",
            """
            plugins { java; `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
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
        manifest.readLines().assertIsEqualTo(
            listOf(
                "publication-fingerprints-v1\t1\tjvm\tcomplete",
                "sample\t:\talias\torg.example\tother\t2\tpom\t" + evidence("build/publications/alias/pom-default.xml"),
                "sample\t:\tmain\torg.example\tsample\t1\tjar\t" + evidence("build/libs/sample-1.jar"),
                "sample\t:\tmain\torg.example\tsample\t1\tjar\tsources" + evidence("build/libs/sample-1-sources.jar"),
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
