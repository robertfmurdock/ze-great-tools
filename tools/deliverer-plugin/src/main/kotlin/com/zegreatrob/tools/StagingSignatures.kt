package com.zegreatrob.tools

import java.io.File

internal fun File.verifiedSignatures(payloads: List<File>, inputs: Set<File>, hashes: Map<File, String>): Map<File, String> {
    val policy = fileDigest()
    val signedInputs = inputs.filter { File("$it.asc") in inputs }
    val staged = payloads.groupBy { hashes.getValue(it) }
    require(signedInputs.groupingBy { hashes.getValue(it) }.eachCount() == staged.mapValues { it.value.size }) {
        "Signed producer inputs differ from staged payloads: $payloads, $inputs"
    }
    return signedInputs.associate { input ->
        val digest = hashes.getValue(input)
        val signer = verifiedSigner(input)
        staged.getValue(digest).forEach { require(verifiedSigner(it) == signer) { "Different signer for $it" } }
        File("$input.asc") to "signed:$policy:$signer:$digest"
    }
}

internal fun File.verifiedSigner(payload: File, label: String = payload.path): String {
    require(isAbsolute && isFile) { "Expected an absolute public keyring path: $this" }
    val signature = File("$payload.asc")
    require(signature.isFile && signature.canonicalFile.parentFile == payload.canonicalFile.parentFile) { "Missing signature at $label ($signature)" }
    val process = ProcessBuilder("gpgv", "--status-fd", "1", "--keyring", path, signature.path, payload.path)
        .redirectError(ProcessBuilder.Redirect.DISCARD).start()
    val status = process.inputStream.bufferedReader().use { it.readLines() }
    val valid = status.singleOrNull { it.startsWith("[GNUPG:] VALIDSIG ") }
    require(process.waitFor() == 0 && valid != null) { "Invalid or untrusted signature for $label ($signature)" }
    return valid.split(' ')[2]
}
