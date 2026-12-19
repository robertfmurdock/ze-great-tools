package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.io.File

class PublicationComparisonFunctionalTest : FingerprintFunctionalTestBase() {
    private val header = "publication-fingerprints-v1\t1\tjvm\tcomplete"
    private val report get() = fileUnderProject("build/publication-comparison.tsv")

    @Test
    fun `saved manifests explain POM and classifier differences independently of owner and row order`() = setup(object {
        val binary = entry("plugin", "jar")
        val marker = entry("marker")
    }) {
        writeProject("reader", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        writeProjectFile("old.tsv", listOf(header, binary, entry("plugin"), entry("old"), marker).joinToString("\n"))
        writeProjectFile(
            "new.tsv",
            listOf(header, marker.replace("original", "renamed"), entry("new"), entry("plugin", hash = 'b'), entry("plugin", "jar", "sources"), binary).joinToString("\n"),
        )
    } exercise {
        compare()
    } verify { result ->
        result.output.trim().assertIsEqualTo(
            """
            g:marker:1 unchanged
            g:new:1 added | added pom
            g:old:1 removed | removed pom
            g:plugin:1 changed | added jar:sources | changed pom
            """.trimIndent(),
        )
        report.readLines().assertIsEqualTo(
            listOf(
                "publication-comparison-v1\tcomplete",
                "g\tmarker\t1\tunchanged",
                "g\tnew\t1\tadded\tpom\t\tadded",
                "g\told\t1\tremoved\tpom\t\tremoved",
                "g\tplugin\t1\tchanged\tjar\tsources\tadded",
                "g\tplugin\t1\tchanged\tpom\t\tchanged",
            ),
        )
    }

    @TestFactory
    fun `unusable candidates replace previous results with a reason`() = listOf(
        header.replace("complete", "incomplete") to "incomplete candidate",
        header.replace("jvm", "js") to "target mismatch (jvm vs js)",
        header.replace("\t1\t", "\t2\t") to "build version mismatch (1 vs 2)",
        header.replace("v1", "v2") to "unsupported candidate format",
        "" to "invalid candidate header",
        null to "missing candidate",
        "$header\n${entry("p").dropLast(1)}" to "invalid candidate row 2",
        "$header\n${entry("p")}\n${entry("p")}" to "duplicate candidate role for g:p",
        "$header\n${entry("p", "jar")}" to "missing candidate POM for g:p",
        "$header\n${entry("p").replace("\t1\t", "\t2\t")}" to "publication version mismatch for g:p (1 vs 2)",
    ).mapIndexed { index, (candidate, reason) ->
        dynamicTest(reason) {
            setup(object {
                val reader = projectDir("reader-$index")
            }) {
                writeSettings(reader, "reader")
                reader.resolve("build.gradle.kts").writeText("""plugins { id("com.zegreatrob.tools.fingerprint") }""")
                reader.resolve("old.tsv").writeText("$header\n${entry("p")}")
                candidate?.let { reader.resolve("new.tsv").writeText(it) }
                reader.resolve("build").mkdirs()
                reader.resolve("build/publication-comparison.tsv").writeText("publication-comparison-v1\tcomplete\n")
            } exercise {
                compare(reader)
            } verify { result ->
                result.output.trim().assertIsEqualTo("Publication comparison unavailable: $reason")
                reader.resolve("build/publication-comparison.tsv").readLines()
                    .assertIsEqualTo(listOf("publication-comparison-v1\tunavailable\t$reason"))
            }
        }
    }

    private fun entry(id: String, extension: String = "pom", classifier: String = "", hash: Char = 'a') = "original\t:\t$id\tg\t$id\t1\t$extension\t$classifier\t5\t${hash.toString().repeat(64)}"

    private fun compare(reader: File = testProjectDir) = gradle(reader, "comparePublicationFingerprints", "--baseline=old.tsv", "--candidate=new.tsv", "-q", "--offline")
}
