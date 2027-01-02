package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DeliveryEvidenceTest {
    @TempDir
    lateinit var directory: File

    private val jarLabel = "central for sample:plugin:1 (jar)"
    private val markerLabel = "@portal for sample.example:sample.example.gradle.plugin:1 (pom)"

    @Test
    fun `a retained jar with matching bytes still needs its own signature`() = setup(object {
        val jar = directory.resolve("plugin-1.jar")
        val ring = directory.resolve("trusted.gpg")
    }) {
        jar.writeText("retained")
        createKey(ring)
    } exercise {
        val hash = jar.fileDigest()
        runCatching { directory.checkDelivery(jar.name, hash, jarLabel, ring) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Missing signature at $jarLabel ($jar.asc)")
    }

    @Test
    fun `a trusted POM signature cannot authenticate the retained jar`() = setup(object {
        val jar = directory.resolve("plugin-1.jar")
        val pom = directory.resolve("plugin-1.pom")
        val ring = directory.resolve("trusted.gpg")
    }) {
        jar.writeText("retained")
        pom.writeText("<project/>")
        createKey(ring)
        sign(pom, ring).copyTo(File("$jar.asc"))
    } exercise {
        val hash = jar.fileDigest()
        runCatching { directory.checkDelivery(jar.name, hash, jarLabel, ring) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Invalid or untrusted signature for $jarLabel ($jar.asc)")
    }

    @Test
    fun `a valid signature leaves only the marker metadata mismatch for the same target`() = setup(object {
        val staged = marker("staged.pom", "plugin", "Producer")
        val delivered = marker("portal.pom", "plugin", "Changed")
        val ring = directory.resolve("trusted.gpg")
    }) {
        createKey(ring)
        sign(delivered, ring)
    } exercise {
        val hash = staged.fileDigest()
        runCatching { directory.checkDelivery(delivered.name, hash, markerLabel, ring, staged) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Marker metadata differs at $markerLabel (same declared target sample:plugin:1)")
    }

    @Test
    fun `a redirected Portal marker reports the observed and expected plugin coordinates`() = setup(object {
        val staged = marker("staged.pom", "plugin", "Producer")
        val delivered = marker("portal.pom", "other", "Producer")
    }) exercise {
        val hash = staged.fileDigest()
        runCatching { directory.checkDelivery(delivered.name, hash, markerLabel, null, staged) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Marker target differs at $markerLabel (sample:other:1, expected sample:plugin:1)")
    }

    private fun marker(path: String, target: String, name: String) = directory.resolve(path).apply {
        writeText(
            """
            <project><name>$name</name><dependencies><dependency>
                <groupId>sample</groupId><artifactId>$target</artifactId><version>1</version>
            </dependency></dependencies></project>
            """.trimIndent(),
        )
    }

    private fun createKey(ring: File) {
        gpg("--quick-generate-key", "release", "ed25519", "sign", "0")
        gpg("--output", ring.path, "--export", "release")
    }

    private fun sign(file: File, ring: File): File {
        gpg("--armor", "--detach-sign", file.path)
        val signature = File("$file.asc")
        check(ProcessBuilder("gpgv", "--keyring", ring.path, signature.path, file.path).start().waitFor() == 0)
        return signature
    }

    private fun gpg(vararg args: String) {
        val process = ProcessBuilder("gpg", "--homedir", directory.path, "--batch", "--pinentry-mode", "loopback", "--passphrase", "", *args)
            .redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        check(process.waitFor() == 0) { output }
    }
}
