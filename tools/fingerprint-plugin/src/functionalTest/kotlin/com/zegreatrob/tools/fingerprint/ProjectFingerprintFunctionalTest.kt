package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import java.io.File

class ProjectFingerprintFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `legacy included build preserves aggregate comparison but makes project comparison unavailable`() = setup(object {
        val app = projectDir("app")
        val legacy = projectDir("legacy")
    }) {
        writeSettings(app, "app", "legacy")
        writeSettings(legacy, "legacy")
        writeProjectFile(
            "app/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.aggregateFingerprints { publicationManifest.unsetConvention() }
            fingerprintConfig { includedBuilds.add("legacy") }
            """,
        )
        writeProjectFile(
            "legacy/build.gradle.kts",
            """
            tasks.register("generateFingerprint") {
                val dir = layout.buildDirectory
                doLast {
                    dir.get().asFile.mkdirs()
                    dir.file("fingerprint.txt").get().asFile.writeText("old hash")
                    dir.file("fingerprint-manifest.log").get().asFile.writeText("pluginVersion|old|")
                }
            }
            """,
        )
    } exercise {
        gradle(app, "aggregateFingerprints")
        aggregateFingerprintFile(app).copyTo(app.resolve("expected.txt"))
        gradleStdout(app, "compareAggregateFingerprints", "-PfingerprintCompareToFile=expected.txt", "compareProjectFingerprints", "-q").trim().lines()
    } verify { lines ->
        lines.sorted().assertIsEqualTo(listOf("FINGERPRINT_MATCH=true", "Project comparison unavailable: incomplete current manifest"))
    }

    @Test
    fun `legacy release without project manifest still matches the aggregate`() = setup(object {
        val expected = fileUnderProject("previous.txt")
    }) {
        writeProject("legacy", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        gradle(testProjectDir, "aggregateFingerprints")
        aggregateFingerprintFile(testProjectDir).copyTo(expected)
    } exercise {
        gradleStdout(
            testProjectDir,
            "compareAggregateFingerprints",
            "-PfingerprintCompareToFile=previous.txt",
            "compareProjectFingerprints",
            "--baseline=missing.tsv",
            "-q",
        ).trim().lines()
    } verify { lines ->
        lines.sorted().assertIsEqualTo(listOf("FINGERPRINT_MATCH=true", "Project comparison unavailable: missing baseline"))
    }

    @Test
    fun `changing version and target regenerates the project header and reports it against the saved baseline`() = setup(object {
        val previous = fileUnderProject("previous.tsv")
        val current = fileUnderProject("build/project-fingerprints.tsv")
    }) {
        writeProject(
            "sample",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.aggregateFingerprints {
                publicationManifest.unsetConvention()
                targetSelection.set(providers.gradleProperty("target").orElse("default"))
            }
            """,
        )
        gradle(testProjectDir, "aggregateFingerprints", "-Pversion=1")
        current.copyTo(previous)
    } exercise {
        gradleStdout(testProjectDir, "compareProjectFingerprints", "--baseline=previous.tsv", "-Pversion=2", "-Ptarget=linuxX64", "-q")
    } verify { report ->
        previous.readLines().first().assertIsEqualTo("fingerprint-v1\t1\tdefault")
        val expectedHeader = "fingerprint-v1\t2\tlinuxX64"
        current.readLines().first().assertIsEqualTo(expectedHeader)
        report.trim().assertIsEqualTo("Project comparison unavailable: incompatible format, version or target selection (expected $expectedHeader)")
    }

    @Test
    fun `independent compile input and resource edits retain both reasons alongside project additions and removals`() = setup(object {
        val dependency = writeProjectFile("dependency.txt", "original")
    }) {
        writeProject("sample", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        settingsFile.appendText("\ninclude(\"both\", \"dependencyOnly\", \"old\")")
        projectDir("old")
        listOf("both", "dependencyOnly").forEach {
            writeProjectFile(
                "$it/build.gradle.kts",
                """
                plugins { java }
                dependencies { implementation(files("../dependency.txt")) }
                """,
            )
        }
        gradle(testProjectDir, "aggregateFingerprints")
        fileUnderProject("build/project-fingerprints.tsv").copyTo(fileUnderProject("previous.tsv"))
        dependency.writeText("updated")
        writeProjectFile("both/src/main/resources/new.txt", "new")
        projectDir("new")
        settingsFile.writeText(settingsFile.readText().replace("old", "new"))
    } exercise {
        gradleStdout(testProjectDir, "compareProjectFingerprints", "--baseline=previous.tsv", "-q").trim().lines()
    } verify { lines ->
        lines.assertIsEqualTo(
            listOf(
                "sample : unchanged",
                "sample :both directly-changed dependency-affected | changed artifact both.jar | changed classpath dependency.txt | added source both/src/main/resources/new.txt",
                "sample :dependencyOnly dependency-affected | changed classpath dependency.txt",
                "sample :new added",
                "sample :old removed",
            ),
        )
    }

    @Test
    fun `producer change reaches consumer classpath while test edits leave unrelated project unchanged`() = setup(object {
        val producer = writeProjectFile("producer/src/main/resources/value.txt", "before")
        val baseline = fileUnderProject("previous.tsv")
    }) {
        writeProject("sample", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        settingsFile.appendText("\ninclude(\"producer\", \"consumer\", \"unrelated\")")
        listOf("producer", "consumer", "unrelated").forEach {
            writeProjectFile("$it/build.gradle.kts", "plugins { java }")
        }
        fileUnderProject("consumer/build.gradle.kts").appendText("\ndependencies { implementation(project(\":producer\")) }")
        gradle(testProjectDir, "aggregateFingerprints")
        fileUnderProject("build/project-fingerprints.tsv").copyTo(baseline)
        producer.writeText("after")
        writeProjectFile("unrelated/src/test/resources/test.txt", "test only")
    } exercise {
        gradleStdout(testProjectDir, "compareProjectFingerprints", "--baseline=previous.tsv", "-q").trim().lines()
    } verify { lines ->
        lines.map { it.substringBefore(" |") }.assertIsEqualTo(
            listOf("sample : unchanged", "sample :consumer dependency-affected", "sample :producer directly-changed", "sample :unrelated unchanged"),
        )
        lines[1].contains("classpath producer.jar").assertIsEqualTo(true)
        lines[2].contains("source producer/src/main/resources/value.txt").assertIsEqualTo(true)
    }

    @Test
    fun `relocated composite keeps duplicate project paths and build inputs distinct`() = setup(object {
        val first = composite("first")
        val second = composite("second")
    }) exercise {
        listOf(first, second).map { dir ->
            gradle(dir, ":aggregateFingerprints", "--configuration-cache")
            dir.resolve("build/project-fingerprints.tsv").readText()
        }
    } verify { manifests ->
        manifests.first().assertIsEqualTo(manifests.last())
        val manifest = manifests.first()
        manifest.contains(testProjectDir.path).assertIsEqualTo(false)
        listOf("app", ":lib").forEach { build ->
            manifest.contains("$build\t:nested:shared\tsource\tnested/shared/src/main/resources/value.txt\t").assertIsEqualTo(true)
            manifest.contains("$build\t@build\tsource\tmarker.txt\t").assertIsEqualTo(true)
        }
    }

    private fun composite(checkout: String): File {
        val app = projectDir("$checkout/app")
        val lib = projectDir("$checkout/lib")
        writeSettings(app, "app", "lib")
        writeSettings(lib, "lib")
        listOf(app, lib).forEach { dir ->
            dir.resolve("settings.gradle.kts").appendText("\ninclude(\":nested:shared\")")
            dir.resolve("marker.txt").writeText(dir.name)
            dir.resolve("build.gradle.kts").writeText(
                """
                plugins { id("com.zegreatrob.tools.fingerprint") }
                tasks.generateFingerprint { sources.from(file("marker.txt")) }
                """.trimIndent(),
            )
            writeProjectFile("$checkout/${dir.name}/nested/shared/build.gradle.kts", "plugins { java }")
            writeProjectFile("$checkout/${dir.name}/nested/shared/src/main/resources/value.txt", dir.name)
        }
        app.resolve("build.gradle.kts").appendText("\nfingerprintConfig { includedBuilds.add(\"lib\") }")
        return app
    }
}
