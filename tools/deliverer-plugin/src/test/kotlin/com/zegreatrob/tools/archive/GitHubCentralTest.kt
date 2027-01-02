package com.zegreatrob.tools.archive

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class GitHubCentralTest {
    @TempDir lateinit var root: File
    private val policy = ArchivePublication("libraries", "example")
    private val sha = "a".repeat(40)

    @Test
    fun parentCoordinatesCannotHideTheWrongArchivedProject() = setup(object {
        val path = "example/plugin/2.0.0/plugin-2.0.0.pom"
        val parent = "<parent><groupId>example</groupId><artifactId>plugin</artifactId><version>2.0.0</version></parent>"
        val pom = "<project>$parent<groupId>example</groupId><artifactId>wrong</artifactId><version>2.0.0</version></project>"
        val inventory = listOf(":libraries\t:plugin\tmain\texample\tplugin\t2.0.0\tpom\t\t${pom.length}\t${pom.hash()}")
        val archive = root.resolve("central.zip").writeCentral("2.0.0", sha, inventory, mapOf(path to pom))
    }) exercise {
        runCatching { policy.readMavenArchive("2.0.0", archive) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Wrong POM for example:plugin:2.0.0")
    }

    @Test
    fun retainedPluginCannotRequestAnOlderLibraryThanTheReleaseRecord() = setup(object {
        val archive = publishedPlugin(libraryVersion = "1.0.0")
        val assignments = mapOf("example:plugin" to "2.0.0", "example:lib" to "3.0.0")
    }) exercise {
        runCatching { policy.verifyCentral(archive, "2.0.0", sha, assignments) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Unexpected managed dependency version in example:plugin")
    }

    private val selected = mapOf("example:plugin" to "2.0.0", "example:lib" to "1.0.0")

    @Test
    fun signedPluginCanDependOnARetainedLibrary() = setup(object {
        val archive = publishedPlugin(libraryVersion = "1.0.0")
    }) exercise {
        runCatching { policy.verifyCentral(archive, "2.0.0", sha, selected) }.exceptionOrNull()
    } verify { failure ->
        failure.assertIsEqualTo(null)
    }

    @Test
    fun archiveFromAnotherCommitCannotProveDelivery() = setup(object {
        val archive = publishedPlugin(libraryVersion = "1.0.0")
        val moved = "b".repeat(40)
    }) exercise {
        runCatching { policy.verifyCentral(archive, "2.0.0", moved, selected) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Wrong source revision for 2.0.0")
    }

    @Test
    fun changingThePomAndItsFileChecksumCannotOverrideTheInventory() = setup(object {
        val archive = publishedPlugin(libraryVersion = "1.0.0", changePayload = { it.replace("plugin", "forged") })
    }) exercise {
        runCatching { policy.verifyCentral(archive, "2.0.0", sha, selected) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Corrupt Maven file example/plugin/2.0.0/plugin-2.0.0.pom")
    }

    @Test
    fun consistentArchiveCannotProveAnUnlistedPublication() = setup(object {
        val archive = publishedPlugin(libraryVersion = "1.0.0")
        val extra = selected + ("example:other" to "2.0.0")
    }) exercise {
        runCatching { policy.verifyCentral(archive, "2.0.0", sha, extra) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Missing unique POM for example:other at 2.0.0")
    }

    @Test
    fun matchingDigestOfAnEmptySignatureCannotProveSignedFiles() = setup(object {
        val archive = publishedPlugin(libraryVersion = "1.0.0", signature = "")
    }) exercise {
        runCatching { policy.verifyCentral(archive, "2.0.0", sha, selected) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Empty signature for example/plugin/2.0.0/plugin-2.0.0.pom")
    }

    @Test
    fun comparisonCannotSuppressAConflictingDependencyWithTheWrongGroup() = setup(object {
        val archive = publishedPlugin(libraryVersion = "1.0.0")
        val wrong = ArchivePublication("libraries", "exampl")
        val newerLibrary = selected + ("example:lib" to "3.0.0")
    }) exercise {
        runCatching { wrong.verifyCentral(archive, "2.0.0", sha, newerLibrary) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Unexpected managed group for example:lib")
    }

    @Test
    fun comparisonCannotUseStaleChecksumEvidence() = setup(object {
        val path = "example/plugin/2.0.0/plugin-2.0.0.pom"
        val pom = "<project><groupId>example</groupId><artifactId>plugin</artifactId><version>2.0.0</version></project>"
        val inventory = listOf(":libraries\t:plugin\tmain\texample\tplugin\t2.0.0\tpom\t\t${pom.length}\t${pom.hash()}")
        val archive = root.resolve("central.zip").writeCentral("2.0.0", sha, inventory, mapOf(path to pom), sidecars = mapOf("$path.sha1" to "0".repeat(40)))
    }) exercise {
        runCatching { policy.verifyCentral(archive, "2.0.0", sha, selected) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Wrong checksum for $path.sha1")
    }

    private fun publishedPlugin(libraryVersion: String, signature: String = "signed", changePayload: (String) -> String = { it }): File {
        val path = "example/plugin/2.0.0/plugin-2.0.0.pom"
        val pom = """
            <project><groupId>example</groupId><artifactId>plugin</artifactId><version>2.0.0</version>
            <dependencies><dependency><groupId>example</groupId><artifactId>lib</artifactId><version>$libraryVersion</version></dependency></dependencies>
            </project>
        """.trimIndent()
        val inventory = listOf(
            ":libraries\t:lib\tmain\texample\tlib\t$libraryVersion\tpom\t\t0\t${"".hash()}",
            ":libraries\t:plugin\tmain\texample\tplugin\t2.0.0\tpom\t\t${pom.length}\t${pom.hash()}",
        )
        return root.resolve("central.zip").writeCentral("2.0.0", sha, inventory, mapOf(path to changePayload(pom)), signature)
    }
}

private fun String.hash() = MessageDigest.getInstance("SHA-256").digest(toByteArray()).toHexString()

internal fun File.writeCentral(origin: String, sha: String, inventory: List<String>, payloads: Map<String, String>, signature: String = "signed", sidecars: Map<String, String> = emptyMap()): File = apply {
    val files = payloads + payloads.keys.associate { "$it.asc" to signature } + sidecars
    ZipOutputStream(outputStream()).use { zip ->
        fun entry(name: String, text: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(text.toByteArray())
        }
        entry("inventory.tsv", "Central-v1\t$origin\t$sha\n" + inventory.joinToString("\n"))
        entry("files.tsv", files.entries.joinToString("\n") { (path, text) -> "$path\t${text.hash()}" })
        files.forEach(::entry)
    }
}
