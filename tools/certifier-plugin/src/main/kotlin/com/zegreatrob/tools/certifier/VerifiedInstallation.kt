package com.zegreatrob.tools.certifier

import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.util.Base64

internal const val DEFAULT_STORE_PASSWORD = "changeit"

internal class VerifiedInstallation(home: File, private val alias: String) {
    private val store = home.resolve("lib/security/cacerts")
    private val target = "home=$home store=$store alias=$alias"

    fun install(input: File, importCertificate: (ByteArray) -> Int): String {
        val expected = try {
            CertificateFactory.getInstance("X.509").generateCertificates(input.readCertificateObject().inputStream()).single()
        } catch (cause: Exception) {
            throw IllegalArgumentException("Expected one X.509 certificate at $input. $target", cause)
        }
        val request = "$target expected SHA-256=${expected.fingerprint()}"
        val actual = readEntry(request) ?: importAndReadBack(expected, request, importCertificate)
        val report = "$request observed SHA-256=${actual.fingerprint()}"
        check(expected.encoded.contentEquals(actual.encoded)) {
            "Certificate conflict. $report. Verify ownership and rotate on a fresh dedicated JDK or coordinate removal with its owner."
        }
        return "Verified certificate. $report"
    }

    private fun importAndReadBack(expected: Certificate, request: String, importCertificate: (ByteArray) -> Int): Certificate {
        val exit = try {
            importCertificate(expected.encoded)
        } catch (cause: Exception) {
            throw IllegalStateException("Cannot run keytool. $request", cause)
        }
        check(exit == 0) { "Certificate import failed (exit $exit). $request" }
        return readEntry(request) ?: error("Missing entry after import. $request")
    }

    private fun readEntry(request: String): Certificate? {
        val keys = try {
            KeyStore.getInstance(store, DEFAULT_STORE_PASSWORD.toCharArray())
        } catch (cause: Exception) {
            throw IllegalStateException("Cannot read trust store. $request", cause)
        }
        if (!keys.containsAlias(alias)) return null
        check(keys.isCertificateEntry(alias)) { "Alias is not a trusted certificate entry. $request" }
        return keys.getCertificate(alias) ?: error("Unreadable certificate. $request")
    }
}

private fun Certificate.fingerprint() = MessageDigest.getInstance("SHA-256").digest(encoded).joinToString("") { "%02x".format(it) }

private val pem = Regex("""\s*-----BEGIN (CERTIFICATE|PKCS7)-----\s+([A-Za-z0-9+/=\s]+)-----END \1-----\s*""")

private fun File.readCertificateObject(): ByteArray {
    val input = readBytes()
    val der = if (input.first() == 0x30.toByte()) {
        input
    } else {
        val body = requireNotNull(pem.matchEntire(input.decodeToString())).groupValues[2]
        Base64.getDecoder().decode(body.filterNot(Char::isWhitespace))
    }
    // CertificateFactory can skip trailing garbage. Require a single definite-length ASN.1 sequence.
    require(der.first() == 0x30.toByte())
    val length = der[1].toInt() and 0xff
    val count = if (length < 128) 0 else length - 128
    require(length != 128 && count <= 4)
    val size = if (count == 0) length.toLong() else (2 until 2 + count).fold(0L) { n, i -> n * 256 + (der[i].toInt() and 0xff) }
    require(size + count + 2 == der.size.toLong())
    return der
}
