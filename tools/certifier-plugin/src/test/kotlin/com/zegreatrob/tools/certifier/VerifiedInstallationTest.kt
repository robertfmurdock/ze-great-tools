package com.zegreatrob.tools.certifier

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.KeyStore
import java.security.cert.CertificateFactory
import kotlin.test.Test

class VerifiedInstallationTest {
    @field:TempDir
    lateinit var home: File

    @Test
    fun successfulExitWithoutWritingTheEntryFailsVerification() = setup(object {
        val installer = VerifiedInstallation(home, "service.crt")
        val input = home.resolve("service.crt")
        val store = home.resolve("lib/security/cacerts")
    }) {
        store.parentFile.mkdirs()
        val empty = KeyStore.getInstance("JKS").apply { load(null, null) }
        store.outputStream().use { empty.store(it, "changeit".toCharArray()) }
        File("src/functionalTest/resources/localhost.crt").inputStream().use {
            input.writeBytes(CertificateFactory.getInstance("X.509").generateCertificate(it).encoded)
        }
    } exercise {
        runCatching { installer.install(input) { 0 } }
    } verify { result ->
        result.exceptionOrNull()?.message?.startsWith("Missing entry after import")
            .assertIsEqualTo(true, result.toString())
    }
}
