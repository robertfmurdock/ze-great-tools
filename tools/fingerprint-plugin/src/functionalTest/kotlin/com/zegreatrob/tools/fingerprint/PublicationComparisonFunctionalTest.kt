package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class PublicationComparisonFunctionalTest : FingerprintFunctionalTestBase() {
    private val header = "publication-fingerprints-v1\t1\tjvm\tcomplete"
    private val report get() = fileUnderProject("build/publication-comparison.tsv")
    private val offlineReader = """
        plugins { id("com.zegreatrob.tools.fingerprint") }
        tasks.generatePublicationFingerprints { doFirst { error("Saved files must bypass generation") } }
    """.trimIndent()

    private val aggregateReader = """
        plugins { id("com.zegreatrob.tools.fingerprint") }
        tasks.aggregateFingerprints {
            targetSelection.set("jvm")
            publicationManifest.set(layout.projectDirectory.file("current.tsv"))
        }
    """.trimIndent()

    @Test
    fun `aggregate and saved comparison ignore consistent owner changes and row order`() = setup(object {
        val original = listOf(entry("marker"), entry("library"), entry("library", "jar"))
        val renamed = original.reversed().map { it.replace("original\t:\t", "other\t:app\trenamed-") }
    }) {
        writeProject("reader", aggregateReader)
        writeProjectFile("old.tsv", inventory(original))
        writeProjectFile("new.tsv", inventory(renamed))
    } exercise {
        Triple(aggregateDigest(original), aggregateDigest(renamed), compare().output)
    } verify { (before, after, comparison) ->
        after.assertIsEqualTo(before)
        comparison.trim().lines().assertIsEqualTo(listOf("g:library:1 unchanged", "g:marker:1 unchanged"))
    }

    @Test
    fun `changed marker POM changes the aggregate digest`() = setup(object {
        val original = entry("marker")
        val changed = entry("marker", hash = 'b')
    }) {
        writeProject("reader", aggregateReader)
    } exercise {
        aggregateDigest(listOf(original)) to aggregateDigest(listOf(changed))
    } verify { (before, after) ->
        after.assertIsNotEqualTo(before)
    }

    @Test
    fun `aggregate fails when the manifest targets another platform`() = setup(object {}) {
        writeProject("reader", aggregateReader)
        writeProjectFile("current.tsv", header.replace("jvm", "js"))
    } exercise {
        gradle(testProjectDir, "aggregateFingerprints", "-Pversion=1", "--offline", expectFailure = true)
    } verify { result ->
        result.output.contains("target mismatch (jvm vs js)").assertIsEqualTo(true, result.output)
    }

    private fun inventory(rows: List<String>) = (listOf(header) + rows).joinToString("\n")

    private fun aggregateDigest(rows: List<String>): String {
        writeProjectFile("current.tsv", inventory(rows))
        gradle(testProjectDir, "aggregateFingerprints", "-Pversion=1", "--isolated-projects", "--offline")
        return aggregateFingerprintFile(testProjectDir).readText()
    }

    @Test
    fun `baseline alone tracks a resource edit and its reversal with configuration cache reuse`() = setup(object {
        val resource = writeProjectFile("src/main/resources/input.txt", "original")
        val args = arrayOf("comparePublicationFingerprints", "--baseline=old.tsv", "-Pversion=1", "--configuration-cache", "--offline")
    }) {
        writeProject(
            "sample",
            """
            plugins { java; `maven-publish`; id("com.zegreatrob.tools.fingerprint") }
            group = "g"
            publishing.publications.create<MavenPublication>("library") { from(components["java"]) }
            """,
        )
        gradle(testProjectDir, "generatePublicationFingerprints", "-Pversion=1", "--offline")
        fileUnderProject("build/publication-fingerprints.tsv").copyTo(fileUnderProject("old.tsv"))
        gradle(testProjectDir, "clean", "--offline")
        resource.writeText("edited")
    } exercise {
        val changed = compareCurrent(*args)
        resource.writeText("original")
        changed to compareCurrent(*args)
    } verify { (changed, restored) ->
        changed.output.lines().contains("g:sample:1 changed | changed jar | changed module").assertIsEqualTo(true, changed.output)
        changed.rows.assertIsEqualTo(
            listOf("publication-comparison-v1\tcomplete", "g\tsample\t1\tchanged\tjar\t\tchanged", "g\tsample\t1\tchanged\tmodule\t\tchanged"),
        )
        restored.output.contains("Configuration cache entry reused").assertIsEqualTo(true, restored.output)
        restored.output.lines().contains("g:sample:1 unchanged").assertIsEqualTo(true, restored.output)
        restored.rows.assertIsEqualTo(listOf("publication-comparison-v1\tcomplete", "g\tsample\t1\tunchanged"))
    }

    private data class Comparison(val output: String, val rows: List<String>)

    private fun compareCurrent(vararg args: String) = Comparison(gradle(testProjectDir, *args).output, report.readLines())

    @Test
    fun `DSL candidate supplies the saved publication without generation`() = setup(object {
        val candidate = "$header\n${entry("library")}"
    }) {
        writeProject("reader", offlineReader + "\ntasks.comparePublicationFingerprints { candidate.set(file(\"new.tsv\")) }")
        writeProjectFile("old.tsv", header)
        writeProjectFile("new.tsv", candidate)
    } exercise {
        gradle(testProjectDir, "comparePublicationFingerprints", "--baseline=old.tsv", "--offline", "-q")
    } verify { result ->
        result.output.trim().assertIsEqualTo("g:library:1 added | added pom")
        report.readLines().assertIsEqualTo(listOf("publication-comparison-v1\tcomplete", "g\tlibrary\t1\tadded\tpom\t\tadded"))
    }

    @Test
    fun `omitted baseline remains unavailable with a saved candidate`() = setup(object {
        val candidate = writeProjectFile("new.tsv", header)
    }) {
        writeProject("reader", offlineReader)
    } exercise {
        gradle(testProjectDir, "comparePublicationFingerprints", "--candidate=${candidate.name}", "--offline", "-q")
    } verify { result ->
        result.output.trim().assertIsEqualTo("Publication comparison unavailable: missing baseline")
        report.readLines().assertIsEqualTo(listOf("publication-comparison-v1\tunavailable\tmissing baseline"))
    }

    @Test
    fun `saved manifests explain POM and classifier differences independently of owner and row order`() = setup(object {
        val binary = entry("plugin", "jar")
        val marker = entry("marker")
    }) {
        writeProject("reader", offlineReader)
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

    @Test
    fun `missing saved candidate replaces a previous complete report without generation`() = unavailableCandidate("missing candidate") {}

    @Test
    fun `invalid saved candidate replaces a previous complete report without generation`() = unavailableCandidate("incomplete candidate") {
        writeProjectFile("new.tsv", header.replace("complete", "incomplete"))
    }

    private fun unavailableCandidate(reason: String, prepareCandidate: () -> Unit) = setup(object {}) {
        writeProject("reader", offlineReader)
        writeProjectFile("old.tsv", inventory(listOf(entry("p"))))
        writeProjectFile("build/publication-comparison.tsv", "publication-comparison-v1\tcomplete")
        prepareCandidate()
    } exercise {
        compare()
    } verify { result ->
        result.output.trim().assertIsEqualTo("Publication comparison unavailable: $reason")
        report.readLines().assertIsEqualTo(listOf("publication-comparison-v1\tunavailable\t$reason"))
    }

    private fun entry(id: String, extension: String = "pom", classifier: String = "", hash: Char = 'a') = "original\t:\t$id\tg\t$id\t1\t$extension\t$classifier\t5\t${hash.toString().repeat(64)}"

    private fun compare() = gradle(testProjectDir, "comparePublicationFingerprints", "--baseline=old.tsv", "--candidate=new.tsv", "-q", "--offline")
}
