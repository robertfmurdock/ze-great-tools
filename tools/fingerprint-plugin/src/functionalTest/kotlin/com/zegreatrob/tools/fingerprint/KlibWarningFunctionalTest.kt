package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import java.io.DataOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class KlibWarningFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `parallel project and Maven routes name each producer once and give advice once per build`() = setup(object {}) {
        writeProject(
            "sample%build",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            tasks.generateFingerprint {
                publishedArtifacts.from("project.klib", "shared.klib")
                classpath.from("dependency.klib")
            }
            publishing.publications.create<MavenPublication>("js") {
                artifact(file("publication.klib"))
                artifact(file("shared.klib")) { classifier = "shared" }
            }
            """,
        )
        val project = fileUnderProject("project.klib")
        writeKlibWithCheckoutPath(project)
        listOf("publication", "shared", "dependency").forEach { project.copyTo(fileUnderProject("$it.klib")) }
    } exercise {
        gradle(testProjectDir, "aggregateFingerprints", "generatePublicationFingerprints", "--isolated-projects", "--parallel")
    } verify { result ->
        val warnings = result.output.lines().filter { "KLIB checkout path" in it }
        val advice = " Moving the checkout may change the bytes. " +
            "Investigate -Xklib-relative-path-base and check source-map resolution if adopted."
        warnings.count { it.endsWith(advice) }.assertIsEqualTo(1, result.output)
        warnings.map { it.removeSuffix(advice) }.sorted().assertIsEqualTo(
            listOf("project", "publication", "shared").map {
                "KLIB checkout path in sample%build : $it.klib (default/ir/strings.knt)."
            },
        )
    }

    private fun writeKlibWithCheckoutPath(file: File) {
        val source = "${testProjectDir.canonicalFile.invariantSeparatorsPath}/src/File.kt".toByteArray()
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
    }
}
