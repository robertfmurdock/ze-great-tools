package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class FingerprintDependencyFunctionalTest : FingerprintFunctionalTestBase() {

    @Test
    fun `fingerprint changes when dependencies are modified`() = setup(object {
        val baseBuildScript = kmpBuild()
        val dependencyChange = """
            kotlin {
                sourceSets {
                    val commonMain by getting {
                        dependencies {
                            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
                        }
                    }
                }
            }
        """.trimIndent()
    }) {
        writeSettings("dependency-test")
        writeBuild(baseBuildScript)
    } exercise {
        val baseline = runFingerprintWithManifest()
        writeBuildWith(base = baseBuildScript, extra = dependencyChange)
        val afterChange = runFingerprintWithManifest()
        Pair(baseline, afterChange)
    } verify { (baseline, afterChange) ->
        assertManifestContainsDependencyIngredients(baseline.manifest, context = "baseline")
        assertManifestContainsDependencyIngredients(afterChange.manifest, context = "after dependency change")

        assertFingerprintChanged(baseline.hash, afterChange.hash, "Fingerprint should have changed!")
        (baseline.manifest != afterChange.manifest).assertIsEqualTo(
            true,
            "Manifest should change when non-test dependencies change.\n--- first ---\n${baseline.manifest}\n--- second ---\n${afterChange.manifest}",
        )
    }

    @Test
    fun `fingerprint changes when JS dependencies are modified`() = setup(object {
        val baseBuildScript = kmpBuild(
            kotlinBlock = """
                kotlin {
                    js { browser() }
                }
            """.trimIndent(),
        )
        val dependencyChange = """
            kotlin {
                sourceSets {
                    val jsMain by getting {
                        dependencies {
                            implementation("org.jetbrains.kotlinx:kotlinx-html-js:0.9.1")
                        }
                    }
                }
            }
        """.trimIndent()
    }) {
        writeSettings("js-test")

        writeBuild(baseBuildScript)
    } exercise {
        val baseline = runFingerprintWithManifest()

        writeBuildWith(
            base = baseBuildScript,
            extra = dependencyChange,
        )

        val afterChange = runFingerprintWithManifest()

        Pair(baseline, afterChange)
    } verify { (baseline, afterChange) ->
        assertManifestContainsDependencyIngredients(baseline.manifest, context = "baseline")
        assertManifestContainsDependencyIngredients(afterChange.manifest, context = "after dependency change")

        assertFingerprintChanged(baseline.hash, afterChange.hash, "JS fingerprint should have changed!")
        (baseline.manifest != afterChange.manifest).assertIsEqualTo(
            true,
            "Manifest should change when JS main dependencies change.\n--- first ---\n${baseline.manifest}\n--- second ---\n${afterChange.manifest}",
        )
    }

    @Test
    fun `fingerprint remains identical when test dependencies change`() = setup(object {
        val baseBuildScript = kmpBuild()
        val testDependencyChange = """
            kotlin {
                sourceSets {
                    val commonTest by getting {
                        dependencies {
                            implementation("org.jetbrains.kotlin:kotlin-test")
                        }
                    }
                }
            }
        """.trimIndent()
    }) {
        writeSettings("test-isolation-check")

        writeBuild(baseBuildScript)
    } exercise {
        val baseline = runFingerprintWithManifest()

        writeBuildWith(
            base = baseBuildScript,
            extra = testDependencyChange,
        )

        val afterChange = runFingerprintWithManifest()

        Pair(baseline, afterChange)
    } verify { (baseline, afterChange) ->
        assertManifestContainsDependencyIngredients(baseline.manifest, context = "baseline")
        assertManifestContainsDependencyIngredients(afterChange.manifest, context = "after test dependency change")

        assertFingerprintUnchanged(baseline.hash, afterChange.hash, "Fingerprint should NOT change for test dependencies!")
        afterChange.manifest.assertIsEqualTo(
            baseline.manifest,
            "Manifest should NOT change for test-only dependency changes.\n--- first ---\n${baseline.manifest}\n--- second ---\n${afterChange.manifest}",
        )
    }

    @Test
    fun `root fingerprint includes KMP child dependency changes after configuration cache reuse`() = rootFingerprint(false)

    @Test
    fun `root fingerprint includes KMP child dependency changes after configuration cache reuse under isolation`() = rootFingerprint(true)

    private fun rootFingerprint(isolated: Boolean) = setup(object {
        val appBuildFile = fileUnderProject("app/build.gradle.kts")
        val dependencyChange = """
            dependencies { "commonMainImplementation"("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3") }
        """.trimIndent()
    }) {
        settingsFile.writeText(
            """
            rootProject.name = "multi-project-root"
            include(":app")
            """.trimIndent(),
        )

        buildFile.writeText(
            """
            plugins { id("com.zegreatrob.tools.fingerprint"); kotlin("multiplatform") version "2.3.0" apply false }
            """.trimIndent(),
        )

        appBuildFile.writeText(
            """
            plugins { kotlin("multiplatform") version "2.3.0"; ${childPlugin(isolated)} }
            kotlin { jvm() }
            repositories { mavenCentral() }
            
            """.trimIndent(),
        )
    } exercise {
        val baseline = rootInputs(isolated)
        appBuildFile.appendText("\n$dependencyChange")
        baseline to cachedFingerprint(isolated)
    } verify { (baseline, changed) ->
        changed.assertReused()
        assertFingerprintChanged(baseline.hash, changed.hash, "Root must include app dependencies")
        baseline.manifest.contains("kotlinx-coroutines-core").assertIsEqualTo(false)
        fingerprintManifestFile().readText().contains("kotlinx-coroutines-core").assertIsEqualTo(true)
    }

    private fun rootInputs(isolated: Boolean): FingerprintRun {
        gradle(testProjectDir, ":generateFingerprint", *configurationCacheArgs(isolated))
        return FingerprintRun(fingerprintFile().readText(), fingerprintManifestFile().readText())
    }

    private fun childPlugin(isolated: Boolean) = if (isolated) """id("com.zegreatrob.tools.fingerprint")""" else ""

    @Test
    fun `root includes the same dependency edit only in the selected child`() = exclusions(false)

    @Test
    fun `root includes the same dependency edit only in the selected child under isolation`() = exclusions(true)

    private fun exclusions(isolated: Boolean) = setup(object {
        val appBuild = fileUnderProject("app/build.gradle.kts")
        val ignoredBuild = fileUnderProject("ignored-lib/build.gradle.kts")
        val dependencyChange =
            """dependencies { implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3") }"""
    }) {
        settingsFile.writeText(
            """
            rootProject.name = "filter-test"
            include(":app", ":ignored-lib")
            """.trimIndent(),
        )

        writeBuild(
            """
            plugins { id("com.zegreatrob.tools.fingerprint"); kotlin("jvm") version "2.3.0" apply false }
            repositories { mavenCentral() }
            fingerprintConfig {
                includedProjects.add("app")
            }
            """.trimIndent(),
        )

        appBuild.writeText("""plugins { kotlin("jvm") version "2.3.0"; ${childPlugin(isolated)} } repositories { mavenCentral() }""")
        ignoredBuild.writeText("""plugins { kotlin("jvm") version "2.3.0" } repositories { mavenCentral() }""")
    } exercise {
        val baseline = rootInputs(isolated)
        ignoredBuild.appendText("\n$dependencyChange")
        val ignored = rootInputs(isolated)
        appBuild.appendText("\n$dependencyChange")
        Triple(baseline, ignored, cachedFingerprint(isolated))
    } verify { (baseline, ignored, selected) ->
        ignored.assertIsEqualTo(baseline)
        selected.assertReused()
        assertFingerprintChanged(ignored.hash, selected.hash, "Root must include app dependencies")
        ignored.manifest.contains("kotlinx-coroutines-core").assertIsEqualTo(false)
        fingerprintManifestFile().readText().contains("kotlinx-coroutines-core").assertIsEqualTo(true)
    }

    @Test
    fun `generated child sources reach the root manifest on a clean isolated build`() = setup(object {
        val child = fileUnderProject("app/build.gradle.kts")
    }) {
        settingsFile.writeText("""include(":app")""")
        writeBuild("""plugins { id("com.zegreatrob.tools.fingerprint") }""")
        writeProjectFile("app/templates/Generated.java", "class Generated {}")
        child.writeText(
            """
            plugins { java; id("com.zegreatrob.tools.fingerprint") }
            val generate by tasks.registering(Copy::class) {
                from("templates")
                into(layout.buildDirectory.dir("generated"))
            }
            sourceSets.main { java.srcDir(generate) }
            """.trimIndent(),
        )
    } exercise {
        gradle(testProjectDir, ":generateFingerprint", "--isolated-projects")
    } verify {
        val manifest = fingerprintManifestFile().readText()
        manifest.contains("source|app/build/generated/Generated.java|").assertIsEqualTo(true, manifest)
    }
}
