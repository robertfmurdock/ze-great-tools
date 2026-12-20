package com.zegreatrob.tools.certifier

import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.util.Base64

internal fun parseCertificate(input: ByteArray): Certificate {
    val der = if (input.firstOrNull() == 0x30.toByte()) input else decodePem(input)
    requireSingleSequence(der)
    return CertificateFactory.getInstance("X.509").generateCertificates(der.inputStream()).single()
}

private val pem = Regex("""\s*-----BEGIN (CERTIFICATE|PKCS7)-----\s+([A-Za-z0-9+/=\s]+)-----END \1-----\s*""")

private fun decodePem(input: ByteArray): ByteArray {
    val body = requireNotNull(pem.matchEntire(input.decodeToString())).groupValues[2]
    return Base64.getDecoder().decode(body.filterNot(Char::isWhitespace))
}

// CertificateFactory can accept a valid prefix and ignore trailing bytes.
private fun requireSingleSequence(der: ByteArray) {
    require(der.size >= 2 && der[0] == 0x30.toByte())
    val length = der[1].toInt() and 0xff
    if (length < 128) {
        require(der.size == 2 + length)
        return
    }
    val lengthBytes = length and 0x7f
    val headerSize = 2 + lengthBytes
    require(lengthBytes in 1..4 && headerSize <= der.size)
    val contentSize = (2 until headerSize).fold(0L) { size, index ->
        size * 256 + (der[index].toInt() and 0xff)
    }
    require(contentSize == (der.size - headerSize).toLong())
}
