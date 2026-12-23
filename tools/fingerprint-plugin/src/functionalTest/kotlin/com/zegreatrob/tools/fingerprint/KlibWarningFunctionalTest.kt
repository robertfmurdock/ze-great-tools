package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.io.DataOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class KlibWarningFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `parallel project and Maven routes name each producer once and give advice once per build`() = setup(object {
        val projectOnly = writeKlibWithCheckoutPath("project.klib")
        val publicationOnly = writeKlibWithCheckoutPath("publication.klib")
        val shared = writeKlibWithCheckoutPath("shared.klib")
        val dependency = writeKlibWithCheckoutPath("dependency.klib")
        val included = projectDir("libraries")
        val includedProducer = writeKlibWithCheckoutPath("shared.klib", included)
    }) {
        writeProject(
            "sample%build",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            tasks.generateFingerprint {
                publishedArtifacts.from("$projectOnly", "$shared")
                classpath.from("$dependency")
            }
            publishing.publications.create<MavenPublication>("js") {
                artifact(file("$publicationOnly"))
                artifact(file("$shared")) { classifier = "shared" }
            }
            """,
        )
        settingsFile.appendText("\nincludeBuild(\"libraries\")")
        writeSettings(included, "libraries")
        included.resolve("build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.generateFingerprint { publishedArtifacts.from("$includedProducer") }
            """.trimIndent(),
        )
    } exercise {
        gradle(
            testProjectDir,
            "aggregateFingerprints",
            "generatePublicationFingerprints",
            ":libraries:generateFingerprint",
            "--isolated-projects",
            "--parallel",
        )
    } verify { result ->
        val warnings = result.output.lines().filter { "KLIB checkout path" in it }
        warnings.assertOnlyProducers(
            "sample%build" to listOf(projectOnly, publicationOnly, shared),
            ":libraries" to listOf(includedProducer),
        )
        warnings.adviceCountByBuild().assertIsEqualTo(mapOf("sample%build" to 1, ":libraries" to 1))
    }

    @Test
    fun `every task that reads the same KLIB fails when warnings are errors`() = setup(object {
        val shared = writeKlibWithCheckoutPath("shared.klib")
        val tasks = listOf(":generateFingerprint", ":indexPublicationFiles")
    }) {
        writeProject(
            "sample",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            fingerprintConfig { warningsAsErrors.set(true) }
            tasks.generateFingerprint { publishedArtifacts.from("$shared") }
            publishing.publications.create<MavenPublication>("js") { artifact(file("$shared")) }
            """,
        )
    } exercise {
        gradle(testProjectDir, *tasks.toTypedArray(), "--continue", expectFailure = true)
    } verify { result ->
        tasks.map { result.task(it)?.outcome }.assertIsEqualTo(listOf(TaskOutcome.FAILED, TaskOutcome.FAILED), result.output)
    }

    private val advice = " Moving the checkout may change the bytes. " +
        "Investigate -Xklib-relative-path-base and check source-map resolution if adopted."

    private fun List<String>.assertOnlyProducers(vararg producersByBuild: Pair<String, List<String>>) {
        val expected = producersByBuild.flatMap { (build, archives) ->
            archives.map { "KLIB checkout path in $build : $it (default/ir/strings.knt)." }
        }
        map { it.removePrefix("WARNING: ").removeSuffix(advice) }.sorted().assertIsEqualTo(expected.sorted())
    }

    private fun List<String>.adviceCountByBuild() = filter { it.endsWith(advice) }
        .groupingBy { it.substringAfter("KLIB checkout path in ").substringBefore(" : ") }
        .eachCount()

    private fun writeKlibWithCheckoutPath(name: String, root: File = testProjectDir): String {
        val file = root.resolve(name)
        val source = "${root.canonicalFile.invariantSeparatorsPath}/src/File.kt".toByteArray()
        val length = if (source.size < 128) {
            byteArrayOf(source.size.toByte())
        } else {
            byteArrayOf((source.size or 128).toByte(), (source.size shr 7).toByte())
        }
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("default/ir/strings.knt"))
            with(DataOutputStream(zip)) {
                writeInt(1)
                writeInt(4 + length.size + source.size)
                writeInt(-1)
                write(length)
                write(source)
            }
        }
        return name
    }
}
