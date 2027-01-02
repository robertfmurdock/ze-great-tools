package com.zegreatrob.tools.archive

import com.zegreatrob.tools.Assignment
import com.zegreatrob.tools.Coordinate
import com.zegreatrob.tools.PublicationAction
import com.zegreatrob.tools.PublicationOwner
import com.zegreatrob.tools.fileDigest
import com.zegreatrob.tools.writeReleaseRecord
import java.io.File
import java.util.zip.ZipOutputStream

private val library = "example/lib/1.0.0/lib-1.0.0.pom"
private val plugin = "example/plugin/2.0.0/plugin-2.0.0.pom"

private fun pom(artifact: String, version: String) = "<project><groupId>example</groupId><artifactId>$artifact</artifactId><version>$version</version></project>"

internal fun File.historicalArchive(candidate: String = "3.0.0", libraryPom: String = pom("lib", "1.0.0")): File {
    val root = this
    val record = root.resolve("release.record")
    val producers = mapOf("libraries" to "lib", "plugins" to "plugin")
    val inventories = producers.mapValues { (build, name) ->
        root.resolve("$build.tsv").apply {
            writeText(
                "publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n" +
                    ":$build\t:$name\tmain\texample\t$name\t1.0.0\tpom\t\t1\t${"a".repeat(64)}\n",
            )
        }
    }
    val plan = producers.entries.associate { (build, name) ->
        val owner = PublicationOwner(":$build", ":$name", "main")
        val version = if (name == "lib") "1.0.0" else "2.0.0"
        val action = if (version == candidate) PublicationAction.ADVANCE else PublicationAction.RETAIN
        Coordinate("example", name) to Assignment(owner, version, action, if (version == candidate) "changed" else "unchanged")
    }
    record.writeReleaseRecord(candidate, plan, inventories)
    val files = mapOf(library to libraryPom, plugin to pom("plugin", "2.0.0"))
    return root.resolve("publications.zip").apply {
        ZipOutputStream(outputStream()).use { zip ->
            zip.entry("release.record", record.readText())
            zip.entry("origins.tsv", "1.0.0\texample:lib\n1.0.0\texample:plugin\n2.0.0\texample:plugin\n")
            zip.entry("files.tsv", "1.0.0\texample:lib\t$library\n2.0.0\texample:plugin\t$plugin\n")
            val hashes = files.entries.joinToString("") { (path, contents) ->
                zip.entry("repository/$path", contents)
                zip.entry("repository/$path.asc", "signature for $path")
                val digest = java.security.MessageDigest.getInstance("SHA-256").digest(contents.toByteArray()).toHexString()
                "$digest  $path\n"
            }
            zip.entry("staged.sha256", "${record.fileDigest()}  release.record\n$hashes")
        }
    }
}

private fun ZipOutputStream.entry(name: String, contents: String) {
    putNextEntry(java.util.zip.ZipEntry(name))
    write(contents.toByteArray())
}
