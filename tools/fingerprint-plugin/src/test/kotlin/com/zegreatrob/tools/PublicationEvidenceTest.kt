package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.MessageDigest

class PublicationEvidenceTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `module redirects and version constraints supply references absent from the POM`() = setup(object {
        val root = Coordinate("sample", "root")
        val jvm = Coordinate("sample", "root-jvm")
        val library = Coordinate("sample", "library")
        val versions = mapOf(root to "1", jvm to "1", library to "2")
        val pom = descriptor("pom-default.xml", "<project/>")
        val module = descriptor(
            "module.json",
            """
            {
              "component": {"group":"sample","module":"root","version":"1"},
              "variants": [
                {"available-at":{"group":"sample","module":"root-jvm","version":"1"}},
                {"dependencyConstraints":[{"group":"sample","module":"library","version":{"requires":"2"}}]}
              ]
            }
            """.trimIndent(),
        )
        val publication = Publication(
            "1",
            mapOf(Role("pom", "") to pom, Role("module", "") to module),
            PublicationOwner(":libraries", ":root", "kotlinMultiplatform"),
        )
    }) exercise {
        publication.references(root, directory, versions)
    } verify { targets ->
        targets.assertIsEqualTo(setOf(jvm, library))
    }

    @Test
    fun `a missing previous inventory stops planning even with a complete candidate`() = setup(object {
        val previous = directory.resolve("previous").apply { mkdirs() }
        val candidate = libraryInventory()
    }) exercise {
        runCatching { planFromInventories(mapOf("libraries" to candidate), previous, "1", "2", directory.resolve("repo")) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Missing comparison inventory for libraries: ${previous.resolve("libraries.tsv")}")
    }

    @Test
    fun `a retained publication needs its JAR even when its POM is available`() = setup(object {
        val previous = directory.resolve("previous").apply { mkdirs() }
        val candidate = libraryInventory()
        val repository = directory.resolve("repo")
        val retained = repository.resolve("sample/lib/1")
    }) {
        candidate.copyTo(previous.resolve("libraries.tsv"))
        retained.mkdirs()
        retained.resolve("lib-1.pom").writeText("<project/>")
    } exercise {
        runCatching { planFromInventories(mapOf("libraries" to candidate), previous, "1", "2", repository) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Missing artifact ${retained.resolve("lib-1.jar")}")
    }

    private fun libraryInventory(): File {
        val pom = directory.resolve("libraries/lib/build/publications/main/pom-default.xml")
        pom.parentFile.mkdirs()
        pom.writeText("<project/>")
        val digest = pom.evidence().digest
        val prefix = ":libraries\t:lib\tmain\tsample\tlib\t1"
        return directory.resolve("libraries/build/publication-fingerprints.tsv").apply {
            parentFile.mkdirs()
            writeText(
                "publication-fingerprints-v1\t1\tdefault\tcomplete\n" +
                    "$prefix\tpom\t\t${pom.length()}\t$digest\n" +
                    "$prefix\tjar\t\t10\t${"a".repeat(64)}\n",
            )
        }
    }

    private fun descriptor(name: String, text: String) = directory.resolve(name).apply { writeText(text) }.evidence()

    private fun File.evidence() = Evidence(length(), MessageDigest.getInstance("SHA-256").digest(readBytes()).toHexString())
}
