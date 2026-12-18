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
    fun `root fingerprint reflects changes in subprojects`() = rootFingerprint(false)

    @Test
    fun `root fingerprint reflects changes in subprojects under isolation`() = rootFingerprint(true)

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
        val baseline = cachedFingerprint(isolated)
        appBuildFile.appendText("\n$dependencyChange")
        baseline to cachedFingerprint(isolated)
    } verify { (baseline, changed) ->
        baseline.assertReused()
        changed.assertReused()
        assertFingerprintChanged(baseline.hash, changed.hash, "Root must include app dependencies")
    }

    private fun childPlugin(isolated: Boolean) = if (isolated) """id("com.zegreatrob.tools.fingerprint")""" else ""

    @Test
    fun `fingerprint ignores unconfigured subprojects`() = exclusions(false)

    @Test
    fun `fingerprint ignores unconfigured subprojects under isolation`() = exclusions(true)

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
        val baseline = cachedFingerprint(isolated)
        ignoredBuild.appendText("\n$dependencyChange")
        val ignored = cachedFingerprint(isolated)
        appBuild.appendText("\n$dependencyChange")
        listOf(baseline, ignored, cachedFingerprint(isolated))
    } verify { runs ->
        runs.forEach { it.assertReused() }
        val (baseline, ignored, configured) = runs
        assertFingerprintUnchanged(baseline.hash, ignored.hash, "Excluded dependencies must not affect the root")
        assertFingerprintChanged(ignored.hash, configured.hash, "Root must include app dependencies")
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
