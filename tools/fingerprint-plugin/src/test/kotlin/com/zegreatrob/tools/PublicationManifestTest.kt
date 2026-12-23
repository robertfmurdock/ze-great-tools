package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory

class PublicationManifestTest {
    private val header = "publication-fingerprints-v1\t1\tjvm\tcomplete"
    private val pom = entry()
    private val publications = listOf(pom, entry("jar"), entry(id = "marker"))

    @TestFactory
    fun `saved comparison and aggregate ignore Gradle owner and row order`() = listOf(
        "consistent Gradle owner rename" to listOf(renamedEntry(), renamedEntry("jar"), renamedEntry(id = "marker")),
        "reversed coordinates and file roles" to publications.reversed(),
    ).map { (change, candidate) ->
        dynamicTest(change) {
            setup(object {
                val baseline = listOf(header) + publications
                val current = listOf(header) + candidate
            }) exercise {
                Triple(comparePublications(baseline, current), contribution(publications), contribution(candidate))
            } verify { (summary, before, after) ->
                summary.assertIsEqualTo("g:marker:1 unchanged\ng:p:1 unchanged")
                after.assertIsEqualTo(before)
            }
        }
    }

    @TestFactory
    fun `saved comparison explains why a candidate is unusable`() = listOf(
        listOf(header.replace("complete", "incomplete")) to "incomplete candidate",
        listOf(header.replace("jvm", "js")) to "target mismatch (jvm vs js)",
        listOf(header.replace("\t1\t", "\t2\t")) to "build version mismatch (1 vs 2)",
        listOf(header.replace("v1", "v2")) to "unsupported candidate format",
        emptyList<String>() to "invalid candidate header",
        listOf(header, pom.dropLast(1)) to "invalid candidate row 2",
        listOf(header, pom, pom) to "duplicate candidate role for g:p",
        listOf(header, entry("jar")) to "missing candidate POM for g:p",
        listOf(header, pom.replace("\t1\t", "\t2\t")) to "publication version mismatch for g:p (1 vs 2)",
    ).map { (candidate, reason) ->
        dynamicTest(reason) {
            setup(object {
                val baseline = listOf(header, pom)
            }) exercise {
                runCatching { comparePublications(baseline, candidate) }
            } verify { result ->
                result.exceptionOrNull()?.message.assertIsEqualTo(reason)
            }
        }
    }

    @TestFactory
    fun `aggregate distinguishes changes to Maven files`() = listOf(
        "POM contents" to listOf(entry(hash = 'b'), entry("jar", "sources")),
        "coordinate" to listOf(pom, entry("jar", "sources")).map { it.replace("\tg\t", "\tother\t") },
        "additional file" to listOf(pom, entry("jar", "sources"), entry("jar")),
        "classifier with identical contents" to listOf(pom, entry("jar", "javadoc")),
    ).map { (change, candidate) ->
        dynamicTest(change) {
            setup(object {
                val original = listOf(pom, entry("jar", "sources"))
            }) exercise {
                contribution(original) to contribution(candidate)
            } verify { (before, after) ->
                after.assertIsNotEqualTo(before)
            }
        }
    }

    @TestFactory
    fun `aggregate rejects incompatible or ambiguous current publications`() = listOf(
        listOf(header.replace("jvm", "js")) to "target mismatch (jvm vs js)",
        listOf(header.replace("\t1\t", "\t2\t")) to "build version mismatch (1 vs 2)",
        listOf(header, pom, entry("jar").replace("original", "other")) to "ambiguous current coordinate g:p",
        listOf(header, pom, pom) to "duplicate current role for g:p",
        listOf(header, entry("jar")) to "missing current POM for g:p",
    ).map { (current, reason) ->
        dynamicTest(reason) {
            setup(object {}) exercise {
                runCatching { parseManifest(current, "current").publicationContribution("1", "jvm") }
            } verify { result ->
                result.exceptionOrNull()?.message.assertIsEqualTo(reason)
            }
        }
    }

    private fun contribution(rows: List<String>) = parseManifest(listOf(header) + rows, "current").publicationContribution("1", "jvm")

    private fun renamedEntry(extension: String = "pom", id: String = "p") = entry(extension, id = id, owner = "other\t:app\trenamed-$id")

    private fun entry(extension: String = "pom", classifier: String = "", hash: Char = 'a', id: String = "p", owner: String = "original\t:\t$id") = "$owner\tg\t$id\t1\t$extension\t$classifier\t5\t${hash.toString().repeat(64)}"
}
