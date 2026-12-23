package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.UUID

class SignedReplayTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `the trusted producer cannot replace an already staged POM`() = setup(SignedPom()) {
        stageTrustedPom()
        pom.writeText("<project><name>changed</name></project>")
        signPom()
    } exercise {
        runCatching { candidate().needsUpload(inputs) }
    } verify { result ->
        result.exceptionOrNull()?.message?.substringBefore(':')
            .assertIsEqualTo("Signed producer inputs differ from staged payloads")
        staged.readText().assertIsEqualTo("<project/>")
    }

    @Test
    fun `replay rejects an edited staged signature even when it still verifies`() = setup(SignedPom()) {
        stageTrustedPom()
        File("$staged.asc").appendText("\n")
        check(ProcessBuilder("gpgv", "--keyring", ring.path, "$staged.asc", staged.path).start().waitFor() == 0)
    } exercise {
        runCatching { candidate().needsUpload(inputs) }
    } verify { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Candidate evidence mismatch for sample:bom:2")
        File("$staged.asc").readText().assertIsEqualTo(signature.readText() + "\n")
    }

    private inner class SignedPom {
        val pom = directory.resolve("pom-default.xml")
        val signature = File("$pom.asc")
        val inputs = setOf(pom, signature)
        private val repository = directory.resolve("repo")
        val ring = directory.resolve("trusted.gpg")
        private val id = Coordinate("sample", "bom")
        val staged = repository.resolve("sample/bom/2/bom-2.pom")

        private fun scratchDirectory() = repository.resolve(".selective-${UUID.randomUUID()}")

        fun candidate(scratch: File = scratchDirectory()) = StagedCandidate(StagingPlan(directory, ring), id, "2", repository, scratch)

        fun stageTrustedPom() {
            gpg("--quick-generate-key", "release", "ed25519", "sign", "0")
            gpg("--output", ring.path, "--export", "release")
            pom.writeText("<project/>")
            signPom()
            val assignment = Assignment(PublicationOwner(":libraries", ":bom", "main"), "2", PublicationAction.ADVANCE, "changed")
            directory.resolve("plan.tsv").writeDecisions(mapOf(id to assignment))
            directory.resolve("libraries.tsv").writeText(
                "publication-fingerprints-v1\t2\tdefault\tcomplete\n" +
                    ":libraries\t:bom\tmain\tsample\tbom\t2\tpom\t\t${pom.length()}\t${pom.fileDigest()}\n",
            )
            val scratch = scratchDirectory()
            val first = candidate(scratch)
            check(first.needsUpload(inputs))
            val pending = scratch.resolve(staged.relativeTo(repository))
            pom.copyTo(pending)
            signature.copyTo(File("$pending.asc"))
            first.complete(inputs)
        }

        fun signPom() = gpg("--local-user", "release", "--armor", "--detach-sign", pom.path)

        private fun gpg(vararg args: String) {
            val process = ProcessBuilder("gpg", "--homedir", directory.path, "--batch", "--yes", "--pinentry-mode", "loopback", "--passphrase", "", *args)
                .redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            check(process.waitFor() == 0) { output }
        }
    }
}
