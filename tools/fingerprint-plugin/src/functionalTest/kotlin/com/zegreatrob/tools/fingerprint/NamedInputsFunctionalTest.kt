package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class NamedInputsFunctionalTest : FingerprintFunctionalTestBase() {

    @Test
    fun removingSharedJarFromServerChangesOnlyItsServerEntry() = setup(object {
        val shared = "shared.jar"
    }) {
        writeConsumer(shared)
    } exercise {
        runFingerprintWithManifest(testProjectDir, "-Pextra=$shared") to runFingerprintWithManifest()
    } verify { (before, after) ->
        after.hash.assertIsNotEqualTo(before.hash)
        val removed = before.manifest.lines().single { it.startsWith("entry|server|shared.jar|") }
        after.manifest.lines().assertIsEqualTo(before.manifest.lines() - removed)
        after.manifest.contains("entry|desktop|shared.jar|").assertIsEqualTo(true)
        after.manifest.contains("entry|server|private.jar|").assertIsEqualTo(true)
    }

    @Test
    fun changingOnlyCompilerUpdatesItsNamedValue() = setup(object {
        val shared = "shared.jar"
    }) {
        writeConsumer(shared)
    } exercise {
        runFingerprintWithManifest() to runFingerprintWithManifest(testProjectDir, "-Pcompiler=2")
    } verify { (before, after) ->
        after.hash.assertIsNotEqualTo(before.hash)
        before.manifest.contains("value|compiler|1\n").assertIsEqualTo(true)
        after.manifest.assertIsEqualTo(before.manifest.replace("value|compiler|1\n", "value|compiler|2\n"))
    }

    @Test
    fun addingAMissingJarCannotReuseAnEarlierFingerprint() = setup(object {
        val missing = "missing.jar"
    }) {
        writeConsumer("shared.jar")
        runFingerprint()
    } exercise {
        gradle(testProjectDir, "generateFingerprint", "-Pextra=$missing", "--configuration-cache", expectFailure = true)
    } verify { result ->
        result.output.contains("Expected a regular file in server: ${testProjectDir.canonicalFile.resolve(missing)}").assertIsEqualTo(true)
    }

    private fun writeConsumer(shared: String) {
        writeProjectFile(shared, "shared")
        writeProjectFile("private.jar", "private")
        writeProject(
            "consumer",
            """
            import com.zegreatrob.tools.fingerprint.FingerprintTask
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.named<FingerprintTask>("generateFingerprint") {
                namedValues.put("compiler", providers.gradleProperty("compiler").orElse("1"))
                namedClasspath("desktop", files("$shared"))
                namedClasspath("server", files("private.jar", providers.gradleProperty("extra").map { listOf(it) }.orElse(emptyList())))
            }
        """,
        )
    }
}
