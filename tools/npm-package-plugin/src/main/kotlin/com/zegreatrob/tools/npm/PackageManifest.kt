package com.zegreatrob.tools.npm

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonPropertyOrder
import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarConstants
import java.io.File
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat
import java.util.zip.GZIPInputStream

private const val EXECUTE_BITS = 0b001_001_001

@JsonPropertyOrder("executable", "sha256", "partialExecuteBits")
internal data class PackageFile(private val executeBits: Int, val sha256: String) {
    val executable get() = executeBits != 0

    // Keep existing fingerprints for files with all or no execute bits.
    @get:JsonInclude(JsonInclude.Include.NON_NULL)
    val partialExecuteBits get() = executeBits.takeUnless { it == 0 || it == EXECUTE_BITS }
}

internal data class PackageContents(val name: String?, val version: String?, val files: Map<String, PackageFile>, val publishable: Boolean)

internal fun File.packageManifest(ignored: Set<String>) = inputStream().packageContents(ignored, name).files

internal fun InputStream.packageContents(ignored: Set<String>, name: String): PackageContents {
    var metadata: Map<*, *>? = null
    val files = sortedMapOf<String, PackageFile>()
    val directories = mutableSetOf<String>()
    GZIPInputStream(buffered()).buffered().use { gzip ->
        val archive = TarArchiveInputStream(gzip, TarConstants.DEFAULT_RCDSIZE)
        generateSequence { archive.nextEntry }.forEach { entry ->
            val path = entry.packagePath()
            if (entry.isDirectory) directories.add(path)
            path.indices.filter { path[it] == '/' }.forEach { directories.add(path.substring(0, it)) }
            if (!entry.isDirectory) {
                require(path !in files) { "Duplicate npm path: $path" }
                val digest = if (path == "package.json") {
                    val fields = metadataMapper.readValue(archive, Map::class.java)
                    metadata = fields
                    metadataMapper.writeValueAsBytes(fields.filterKeys { it !in ignored }).inputStream().digest()
                } else {
                    archive.digest()
                }
                files[path] = PackageFile(entry.mode and EXECUTE_BITS, digest)
            }
        }
        while (true) {
            val padding = gzip.read()
            if (padding == -1) break
            require(padding == 0) { "Unexpected data after npm archive" }
        }
    }
    directories.forEach { require(it !in files) { "Conflicting npm path: $it" } }
    require("package.json" in files) { "Missing package/package.json in $name" }
    val fields = requireNotNull(metadata)
    val publicAccess = "publishConfig" !in fields || fields["publishConfig"] == mapOf("access" to "public")
    val publishable = publicAccess && ("private" !in fields || fields["private"] == false)
    return PackageContents(fields["name"] as? String, fields["version"] as? String, files, publishable)
}

private fun TarArchiveEntry.packagePath(): String {
    val supported = when (linkFlag) {
        TarConstants.LF_NORMAL, TarConstants.LF_OLDNORM -> !isDirectory && !isSparse
        TarConstants.LF_DIR -> size == 0L
        else -> false
    }
    require(isCheckSumOK && supported) { "Invalid npm entry: $name" }
    if (isDirectory && name == "package/") return ""
    val path = name.removePrefix("package/").removeSuffix("/")
    require(name.startsWith("package/") && '\\' !in path && path.split('/').none { it in listOf("", ".", "..") }) {
        "Invalid npm path: $name"
    }
    return path
}

private fun InputStream.digest(): String {
    val hash = MessageDigest.getInstance("SHA-256")
    DigestInputStream(this, hash).transferTo(java.io.OutputStream.nullOutputStream())
    return HexFormat.of().formatHex(hash.digest())
}

private val metadataMapper = ObjectMapper()
    .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
    .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
    .disable(JsonParser.Feature.AUTO_CLOSE_SOURCE)
    .enable(com.fasterxml.jackson.databind.SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
