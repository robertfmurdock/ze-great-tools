package com.zegreatrob.tools

import java.io.File

internal fun File.verifiedSignatures(payloads: List<File>, inputs: Set<File>, hashes: Map<File, String>): Map<File, String> {
    require(isAbsolute && isFile) { "Expected an absolute public keyring path: $this" }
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

private fun File.verifiedSigner(payload: File): String {
    val process = ProcessBuilder("gpgv", "--status-fd", "1", "--keyring", path, "$payload.asc", payload.path)
        .redirectError(ProcessBuilder.Redirect.DISCARD).start()
    val status = process.inputStream.bufferedReader().use { it.readLines() }
    val valid = status.singleOrNull { it.startsWith("[GNUPG:] VALIDSIG ") }
    require(process.waitFor() == 0 && valid != null) { "Invalid or untrusted signature for $payload" }
    return valid.split(' ')[2]
}
