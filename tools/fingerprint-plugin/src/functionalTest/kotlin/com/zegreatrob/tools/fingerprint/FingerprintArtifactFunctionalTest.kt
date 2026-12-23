package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import java.util.jar.JarFile

class FingerprintArtifactFunctionalTest : FingerprintFunctionalTestBase() {
    private data class JarFingerprint(val hash: String, val version: String?)

    @Test
    fun `changing only the Java JAR manifest through buildSrc changes the fingerprint`() = setup(object {
        fun fingerprintJar(): JarFingerprint {
            val hash = runFingerprint()
            val version = JarFile(fileUnderProject("build/libs/library.jar")).use { it.manifest.mainAttributes.getValue("Implementation-Version") }
            return JarFingerprint(hash, version)
        }
    }) {
        writeProject(
            "library",
            """
            plugins {
                java
                id("test.manifest")
                id("com.zegreatrob.tools.fingerprint")
            }
            """,
        )
        writeProjectFile("src/main/java/example/Hello.java", "package example; public class Hello {}")
        manifestConvention("jar", "1")
    } exercise {
        val before = fingerprintJar()
        manifestConvention("jar", "2")
        before to fingerprintJar()
    } verify { (before, after) ->
        before.version.assertIsEqualTo("1")
        after.version.assertIsEqualTo("2")
        after.hash.assertIsNotEqualTo(before.hash)
    }

    @Test
    fun `a buildSrc manifest edit changes the KMP fingerprint and identifies only the JVM JAR`() = setup(object {
        val baseline = fileUnderProject("previous.tsv")
    }) {
        writeProject(
            "library",
            """
            plugins {
                kotlin("multiplatform") version "2.3.0"
                id("test.manifest")
                id("com.zegreatrob.tools.fingerprint")
            }
            repositories { mavenCentral() }
            kotlin { jvm() }
            """,
        )
        writeProjectFile("src/commonMain/kotlin/example/Hello.kt", "package example\nclass Hello")
        manifestConvention("jvmJar", "1")
    } exercise {
        gradle(testProjectDir, "aggregateFingerprints")
        val before = fingerprintFile().readText()
        fileUnderProject("build/project-fingerprints.tsv").copyTo(baseline)
        val originalManifest = fingerprintManifestFile().readLines()
        manifestConvention("jvmJar", "2")
        val comparison = gradle(testProjectDir, "compareProjectFingerprints", "--baseline=previous.tsv", "-q")
        Triple(before, originalManifest, comparison.output.trim())
    } verify { (before, originalManifest, report) ->
        val artifacts = baseline.readLines().filter { it.contains("\tartifact\t") }
        artifacts.map { it.split('\t')[3] }.assertIsEqualTo(listOf("library-jvm.jar", "library-metadata.jar"))
        listOf(originalManifest, fingerprintManifestFile().readLines()).forEach { manifest ->
            manifest.any { it.startsWith("artifact|") && it.contains("library-jvm.jar") }.assertIsEqualTo(true, manifest.toString())
        }
        report.assertIsEqualTo("library : directly-changed | changed artifact library-jvm.jar")
        fingerprintFile().readText().assertIsNotEqualTo(before)
    }

    private fun manifestConvention(task: String, version: String) {
        writeProjectFile("buildSrc/src/main/resources/META-INF/gradle-plugins/test.manifest.properties", "implementation-class=example.JarManifest")
        writeProjectFile(
            "buildSrc/src/main/java/example/JarManifest.java",
            """
            package example;
            import org.gradle.api.Plugin;
            import org.gradle.api.Project;
            import org.gradle.api.tasks.bundling.Jar;
            import java.util.Map;

            public class JarManifest implements Plugin<Project> {
                public void apply(Project project) {
                    project.getTasks().withType(Jar.class).matching(t -> t.getName().equals("$task"))
                        .configureEach(jar -> jar.getManifest().attributes(Map.of("Implementation-Version", "$version")));
                }
            }
            """,
        )
    }
}
