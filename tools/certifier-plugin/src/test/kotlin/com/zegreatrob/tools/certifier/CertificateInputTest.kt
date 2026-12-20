package com.zegreatrob.tools.certifier

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import java.security.cert.CertificateFactory
import kotlin.test.Test

class CertificateInputTest {
    private val factory = CertificateFactory.getInstance("X.509")
    private val certificate = File("src/functionalTest/resources/localhost.crt").inputStream().use {
        factory.generateCertificate(it)
    }

    @Test
    fun rejectsTrailingBytesAfterDerCertificate() = setup(object {
        val input = certificate.encoded + "garbage".toByteArray()
    }) exercise {
        runCatching { parseCertificate(input) }
    } verify { result ->
        (result.exceptionOrNull() is IllegalArgumentException).assertIsEqualTo(true, result.toString())
    }

    @Test
    fun rejectsTrailingBytesAfterSingleCertificatePkcs7() = setup(object {
        val pkcs7 = factory.generateCertPath(listOf(certificate)).getEncoded("PKCS7")
        val input = pkcs7 + "garbage".toByteArray()
    }) exercise {
        runCatching { parseCertificate(input) }
    } verify { result ->
        (result.exceptionOrNull() is IllegalArgumentException).assertIsEqualTo(true, result.toString())
    }
}
