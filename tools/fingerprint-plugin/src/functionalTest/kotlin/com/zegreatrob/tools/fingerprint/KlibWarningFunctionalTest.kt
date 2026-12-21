package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import java.io.DataOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class KlibWarningFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `only producer KLIBs with checkout source paths warn once across both routes`() = setup(object {
        val root = testProjectDir.canonicalFile.invariantSeparatorsPath
        val source = "$root/src/File.kt"
    }) {
        writeProject(
            "sample",
            """
            plugins { `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "example"
            tasks.generateFingerprint {
                publishedArtifacts.from("project.klib", "shared.klib", "neighbor.klib", "other.klib", "resource.klib", "broken.klib")
                classpath.from("dependency.klib")
            }
            publishing.publications.create<MavenPublication>("js") {
                artifact(file("publication.klib"))
                artifact(file("shared.klib")) { classifier = "shared" }
            }
            """,
        )
        klib("project", "$root/src/${"long".repeat(32)}/File.kt")
        listOf("publication", "shared", "dependency").forEach { klib(it, source) }
        klib("resource", "$root/src/File.kt.txt")
        klib("neighbor", "$root-copy/src/File.kt")
        klib("other", source, "default/manifest")
        writeProjectFile("broken.klib", source)
    } exercise {
        gradle(testProjectDir, "aggregateFingerprints", "generatePublicationFingerprints", "--isolated-projects")
    } verify { result ->
        result.output.lines().filter { "KLIB checkout path" in it }.sorted().assertIsEqualTo(
            listOf("project", "publication", "shared").map {
                "KLIB checkout path in sample : $it.klib (default/ir/strings.knt). Moving the checkout may change the bytes. " +
                    "Investigate -Xklib-relative-path-base and check source-map resolution if adopted."
            },
        )
    }

    private fun klib(name: String, path: String, member: String = "default/ir/strings.knt") {
        ZipOutputStream(fileUnderProject("$name.klib").outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(member))
            val bytes = path.toByteArray()
            val length = if (bytes.size < 128) {
                byteArrayOf(bytes.size.toByte())
            } else {
                byteArrayOf((bytes.size or 128).toByte(), (bytes.size shr 7).toByte())
            }
            with(DataOutputStream(zip)) {
                writeInt(1)
                writeInt(4 + length.size + bytes.size)
                writeInt(-1)
                write(length)
                write(bytes)
            }
        }
    }
}
