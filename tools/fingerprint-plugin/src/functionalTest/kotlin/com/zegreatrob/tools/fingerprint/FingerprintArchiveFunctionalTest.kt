package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import java.io.File
import java.util.zip.ZipFile

class FingerprintArchiveFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `clean archive follows relocated aggregate outputs and one included publication manifest on cache reuse`() = setup(object {
        val app = projectDir("app")
        val lib = projectDir("lib")
        val args = arrayOf("clean", "archiveFingerprints", "--configuration-cache")
        val outputs = listOf(
            app.resolve("build/moved/digest.txt"),
            app.resolve("build/aggregate-fingerprint-manifest.log"),
            app.resolve("build/project-fingerprints.tsv"),
            lib.resolve("build/publication-fingerprints.tsv"),
        )
    }) {
        writeSettings(app, "app", "lib")
        writeSettings(lib, "lib")
        writeProjectFile(
            "lib/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            version = "lib-only"
            """,
        )
        writeProjectFile(
            "app/build.gradle.kts",
            """
            import com.zegreatrob.tools.includedPublicationManifest
            plugins { base; id("com.zegreatrob.tools.fingerprint") }
            tasks.generatePublicationFingerprints { doFirst { error("Root publications were not selected") } }
            val evidence = files(tasks.aggregateFingerprints, includedPublicationManifest("lib"))
            tasks.aggregateFingerprints {
                publicationManifest.unsetConvention()
                outputFile.set(layout.buildDirectory.file("moved/digest.txt"))
            }
            tasks.register<Zip>("archiveFingerprints") {
                from(evidence)
                destinationDirectory.set(layout.buildDirectory)
                archiveFileName.set("evidence.zip")
            }
            """,
        )
    } exercise {
        gradle(app, *args)
        val first = app.resolve("build/evidence.zip").entriesByName()
        val repeat = gradle(app, *args)
        first to repeat
    } verify { (first, repeat) ->
        repeat.output.contains("Reusing configuration cache").assertIsEqualTo(true, repeat.output)
        val expected = outputs.sortedBy { it.name }.map { it.name to it.readBytes().toList() }
        first.assertIsEqualTo(expected)
        app.resolve("build/evidence.zip").entriesByName().assertIsEqualTo(expected)
    }

    private fun File.entriesByName() = ZipFile(this).use { zip ->
        zip.entries().asSequence()
            .sortedBy { it.name }
            .map { it.name to zip.getInputStream(it).readBytes().toList() }
            .toList()
    }
}
