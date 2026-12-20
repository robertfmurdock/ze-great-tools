package com.zegreatrob.tools.certifier

import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.Certificate

internal const val DEFAULT_STORE_PASSWORD = "changeit"

internal class VerifiedInstallation(home: File, private val alias: String) {
    private val store = home.resolve("lib/security/cacerts")
    private val target = "home=$home store=$store alias=$alias"

    fun install(input: File, importCertificate: (ByteArray) -> Int): String {
        val expected = try {
            parseCertificate(input.readBytes())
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
