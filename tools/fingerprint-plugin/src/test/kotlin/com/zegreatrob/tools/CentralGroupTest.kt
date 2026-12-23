package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.fingerprint.LocalCentral
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

class CentralGroupTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `a conflicting signature stops recovery before checksums or close`() = conflict(".asc")

    @Test
    fun `a conflicting POM stops recovery before checksums or close`() = conflict("")

    private fun conflict(suffix: String) = setup(InterruptedSubmission("signature")) {
        interrupt()
        remote(suffix).writeText("replacement")
    } exercise {
        runCatching { submit() }
    } verifyAnd { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Conflicting upload sample-1/$pom$suffix")
        central.transitions.assertIsEqualTo(listOf("start"))
        central.uploads.assertIsEqualTo(listOf(pom, "$pom.asc"))
        remote(suffix).readText().assertIsEqualTo("replacement")
    } teardown {
        central.stop()
    }

    @Test
    fun `two matching repositories after a lost start reply prevent upload to either`() = setup(InterruptedSubmission("start")) {
        interrupt()
        central.ambiguous = true
    } exercise {
        runCatching { submit() }
    } verifyAnd { result ->
        result.exceptionOrNull()?.message?.substringAfterLast(", ").assertIsEqualTo("found 2")
        central.transitions.assertIsEqualTo(listOf("start"))
        central.uploads.assertIsEqualTo(emptyList())
    } teardown {
        central.stop()
    }

    @Test
    fun `failed validation after a lost close reply blocks promotion`() = setup(InterruptedSubmission("close")) {
        interrupt()
        central.failedValidation = true
    } exercise {
        runCatching { submit() }
    } verifyAnd { result ->
        result.exceptionOrNull()?.message?.substringBefore('.').assertIsEqualTo("Repository sample-1 is failed, expected closed")
        central.transitions.assertIsEqualTo(listOf("start", "close"))
        central.uploads.assertIsEqualTo(listOf(pom, "$pom.asc", "$pom.md5", "$pom.sha1"))
    } teardown {
        central.stop()
    }

    @Test
    fun `a lost start reply reuses the unique matching repository`() = recover("start")

    @Test
    fun `a lost close reply permits promotion without repeating uploads or close`() = recover("close")

    @Test
    fun `a lost promote reply needs no further writes`() = recover("promote")

    private fun recover(operation: String) = setup(InterruptedSubmission(operation)) {
        interrupt()
    } exercise {
        submit()
    } verifyAnd {
        central.transitions.assertIsEqualTo(listOf("start", "close", "promote"))
        central.uploads.assertIsEqualTo(listOf(pom, "$pom.asc", "$pom.md5", "$pom.sha1"))
        central.publicRoot.resolve(pom).readText().assertIsEqualTo("<project/>")
    } teardown {
        central.stop()
    }

    private inner class InterruptedSubmission(lostReply: String) {
        val pom = "sample/bom/2/bom-2.pom"
        fun remote(suffix: String) = directory.resolve("sonatype/sample-1/$pom$suffix")
        private val stage = directory.resolve("stage")
        val central = LocalCentral(directory.resolve("public")).apply { loseReply = 1 to lostReply }

        fun interrupt() {
            stage.resolve(pom).apply { parentFile.mkdirs() }.writeText("<project/>")
            stage.resolve("$pom.asc").writeText("signature")
            val failure = runCatching { submit() }.exceptionOrNull()
            check(central.loseReply == null)
            check(failure is IOException) { "Expected lost reply, got $failure" }
        }

        fun submit() = CentralGroup(directory.resolve("journal"), CentralService(central.port))
            .submit("sample", stage, listOf(pom))
    }
}
