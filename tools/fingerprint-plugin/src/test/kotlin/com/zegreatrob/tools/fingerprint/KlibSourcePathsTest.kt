package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class KlibSourcePathsTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `finds the long Kotlin path in the second file table`() = checkTable("absolute.knt", "/private/tmp/klib-probe/src/jsMain/kotlin/second", expected = true)

    @Test
    fun `absolute compiler paths identify the checkout`() = checkTable("absolute.knt", "/private/tmp/klib-probe", expected = true)

    @Test
    fun `relative compiler paths no longer identify the checkout`() = checkTable("relative.knt", "/private/tmp/klib-probe", expected = false)

    @Test
    fun `ignores a sibling checkout sharing the same prefix`() = checkTable("absolute.knt", "/private/tmp/klib", expected = false)

    @Test
    fun `ignores a resource with a Kotlin extension inside its filename`() = checkTable("absolute.knt", "/example", expected = false)

    @Test
    fun `ignores checkout paths outside the IR table`() = checkTable("absolute.knt", "/private/tmp/klib-probe", member = "default/manifest", expected = false)

    @Test
    fun `an unreadable archive yields no finding`() = setup(object {
        val archive = directory.resolve("broken.klib").apply { writeText("/checkout/File.kt") }
    }) exercise {
        archive.containsKotlinSourceUnder("/checkout")
    } verify { found ->
        found.assertIsEqualTo(false)
    }

    // Kotlin/JS 2.4.21 jsJar, with and without -Xklib-relative-path-base=/private/tmp/klib-probe.
    // First.kt contains "/example/src/File.kt.txt". The second source path takes two length bytes.
    private fun checkTable(resource: String, root: String, expected: Boolean, member: String = "default/ir/strings.knt") = setup(object {
        val archive = directory.resolve("probe.klib")
    }) {
        ZipOutputStream(archive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(member))
            requireNotNull(javaClass.getResourceAsStream("/klib/$resource")).use { it.copyTo(zip) }
        }
    } exercise {
        archive.containsKotlinSourceUnder(root)
    } verify { found ->
        found.assertIsEqualTo(expected)
    }
}
