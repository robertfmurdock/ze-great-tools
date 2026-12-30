package com.zegreatrob.certifier.functional

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import java.io.File
import java.io.StringWriter
import java.nio.file.Files
import java.security.KeyStore
import java.security.cert.CertificateFactory
import kotlin.test.Test

@Execution(ExecutionMode.SAME_THREAD)
class CertifierPluginFunctionalTest {
    companion object {
        @JvmStatic
        @field:TempDir
        lateinit var home: File
    }

    @field:TempDir
    lateinit var projectDir: File

    private val buildFile by lazy { projectDir.resolve("build.gradle.kts") }
    private val settingsFile by lazy { projectDir.resolve("settings.gradle") }
    private val ignoreFile by lazy { projectDir.resolve(".gitignore") }

    private fun certificatePath() = javaClass.getResource("/localhost.crt")?.toURI()?.path
        ?: error("Test not setup correctly - missing /localhost.crt")

    private fun initializeProjectFiles() {
        settingsFile.writeText("")
        ignoreFile.writeText(".gradle")
    }

    private fun writeBuildFile(certificatePath: String?, jdkSelector: String?) {
        val installCertConfig = buildString {
            if (jdkSelector != null) appendLine("                    jdkSelector = \"$jdkSelector\"")
            if (certificatePath != null) appendLine("                    certificatePath = \"$certificatePath\"")
        }.trimEnd()
        buildFile.writeText(
            """
            plugins {
                id("com.zegreatrob.tools.certifier")
            }

            tasks {
                installCert {
$installCertConfig
                }
            }
            """.trimIndent(),
        )
    }

    private val store get() = home.resolve("lib/security/cacerts")
    private val input get() = projectDir.resolve("service.crt")
    private val bundle by lazy { File(certificatePath()).readText() }
    private val original by lazy { (bundle.substringBefore("-----END CERTIFICATE-----") + "-----END CERTIFICATE-----\n").toByteArray() }
    private val replacement by lazy { certificate(bundle.substringAfter("-----END CERTIFICATE-----").toByteArray()).encoded }

    private fun isolatedRunner(verify: Boolean? = true, certificatePath: String? = input.name, jdkSelector: String? = "21"): GradleRunner {
        val source = File(System.getProperty("java.home"))
        if (!home.resolve("release").exists()) {
            listOf("bin", "lib", "conf", "release").forEach { name ->
                source.resolve(name).walkTopDown().forEach { file ->
                    val target = home.resolve(file.relativeTo(source))
                    if (file.isDirectory) target.mkdirs() else Files.copy(file.toPath(), target.toPath())
                }
            }
        }
        check(store.canonicalFile.startsWith(home.canonicalFile) && (!store.exists() || !Files.isSameFile(store.toPath(), source.resolve("lib/security/cacerts").toPath())))
        val empty = KeyStore.getInstance("JKS").apply { load(null, null) }
        store.outputStream().use { empty.store(it, "changeit".toCharArray()) }
        initializeProjectFiles()
        projectDir.resolve("gradle.properties").writeText(
            """
            org.gradle.java.installations.auto-detect=false
            org.gradle.java.installations.auto-download=false
            org.gradle.java.installations.paths=${home.invariantSeparatorsPath}
            """.trimIndent(),
        )
        writeBuildFile(certificatePath, jdkSelector)
        if (verify != null) buildFile.appendText("\ntasks.installCert { verifyInstallation.set($verify) }\n")
        buildFile.appendText(
            """

            apply(plugin = "java-base")
            val selected = extensions.getByType<JavaToolchainService>().launcherFor {
                languageVersion.set(JavaLanguageVersion.of(21))
            }.get().metadata.installationPath.asFile
            check(selected.canonicalFile == file("${home.invariantSeparatorsPath}").canonicalFile) { "Unsafe selection: ${'$'}selected" }
            """.trimIndent(),
        )
        return GradleRunner.create().withPluginClasspath().withProjectDir(projectDir)
            .withArguments("installCert", "--configuration-cache", "--build-cache", "-Dorg.gradle.java.home=${home.absolutePath}")
    }

    private fun entry() = KeyStore.getInstance(store, "changeit".toCharArray()).getCertificate(input.name)

    private fun certificate(bytes: ByteArray) = CertificateFactory.getInstance("X.509").generateCertificate(bytes.inputStream())

    private fun trusted(bytes: ByteArray): Boolean {
        val probe = File(requireNotNull(javaClass.getResource("/Trusted.java")).toURI())
        val process = ProcessBuilder(home.resolve("bin/java").path, probe.path).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        process.outputStream.use { it.write(bytes) }
        val result = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0)
        return result.toBooleanStrict()
    }

    private fun pkcs7(vararg values: ByteArray) = CertificateFactory.getInstance("X.509")
        .generateCertPath(values.map(::certificate)).getEncoded("PKCS7")

    private fun fingerprint(bytes: ByteArray) = java.util.HexFormat.of().formatHex(
        java.security.MessageDigest.getInstance("SHA-256").digest(certificate(bytes).encoded),
    )

    @Test
    fun rotationAtSamePathFailsAndKeepsOriginalTrust() = setup(object {
        val runner = isolatedRunner()
    }) {
        check(entry() == null && !trusted(original))
        input.writeBytes(original)
    } exercise {
        runner.build()
        input.writeBytes(replacement)
        runner.buildAndFail()
    } verify { conflict ->
        conflict.output.contains("Reusing configuration cache").assertIsEqualTo(true, conflict.output)
        conflict.output.contains("conflict").assertIsEqualTo(true, conflict.output)
        conflict.output.contains("expected SHA-256=${fingerprint(replacement)}").assertIsEqualTo(true, conflict.output)
        conflict.output.contains("observed SHA-256=${fingerprint(original)}").assertIsEqualTo(true, conflict.output)
        conflict.output.contains("changeit").assertIsEqualTo(false)
        entry().assertIsEqualTo(certificate(original))
        trusted(original).assertIsEqualTo(true)
        trusted(replacement).assertIsEqualTo(false)
    }

    @Test
    fun freshStoreAcceptsRotatedDerCertificate() = setup(object {
        val runner = isolatedRunner()
    }) {
        check(entry() == null && !trusted(replacement))
        input.writeBytes(replacement)
    } exercise {
        runner.withArguments(runner.arguments + "--info").build()
    } verify { installed ->
        installed.output.contains("changeit").assertIsEqualTo(false)
        installed.output.contains("home=${home.canonicalPath} store=${store.canonicalPath} alias=${input.name}")
            .assertIsEqualTo(true, installed.output)
        entry().assertIsEqualTo(certificate(replacement))
        trusted(replacement).assertIsEqualTo(true)
        trusted(original).assertIsEqualTo(false)
    }

    @Test
    fun identicalRepeatsSucceedInEnglishAndGerman() = setup(object {
        val runner = isolatedRunner()
    }) {
        input.writeBytes(original)
    } exercise {
        runner.build()
        runner.withEnvironment(System.getenv() + ("JAVA_TOOL_OPTIONS" to "-Duser.language=en")).build() to
            runner.withEnvironment(System.getenv() + ("JAVA_TOOL_OPTIONS" to "-Duser.language=de")).build()
    } verify { (english, german) ->
        english.output.contains("Verified certificate").assertIsEqualTo(true, english.output)
        german.output.contains("Verified certificate").assertIsEqualTo(true, german.output)
        entry().assertIsEqualTo(certificate(original))
    }

    @Test
    fun restoresSinglePkcs7CertificateAfterExternalRemovalWithCachesEnabled() = setup(object {
        val runner = isolatedRunner()
        val clean = store.readBytes()
    }) {
        input.writeBytes(pkcs7(original))
    } exercise {
        runner.build()
        val installed = entry()
        store.writeBytes(clean)
        installed to runner.build()
    } verify { (installed, restored) ->
        installed.assertIsEqualTo(certificate(original))
        restored.output.contains("Reusing configuration cache").assertIsEqualTo(true, restored.output)
        entry().assertIsEqualTo(certificate(original))
    }

    @Test
    fun omittedVerificationWarnsButStillImportsFirstBundledCertificateAndAcceptsEnglishCollision() = setup(object {
        val runner = isolatedRunner(verify = null).withEnvironment(System.getenv() + ("JAVA_TOOL_OPTIONS" to "-Duser.language=en"))
    }) {
        input.writeText(bundle)
    } exercise {
        val imported = runner.build()
        input.writeBytes(replacement)
        imported to runner.withArguments(runner.arguments + "--no-configuration-cache").build()
    } verify { (imported, repeated) ->
        listOf(imported, repeated).forEach { result ->
            val warnings = result.output.lines().filter { it.startsWith("WARNING: ") && "verifyInstallation" in it }
            warnings.size.assertIsEqualTo(1, result.output)
            warnings.single().contains("verifyInstallation.set(false)").assertIsEqualTo(true)
            warnings.single().contains("verifyInstallation.set(true)").assertIsEqualTo(true)
        }
        entry().assertIsEqualTo(certificate(original))
    }

    @Test
    fun rejectsPkcs7ChainWithoutImportingAnEntry() = setup(object {
        val runner = isolatedRunner()
    }) {
        input.writeBytes(pkcs7(original, replacement))
    } exercise {
        runner.buildAndFail()
    } verify { failure ->
        failure.output.contains("Expected one X.509 certificate").assertIsEqualTo(true, failure.output)
        entry().assertIsEqualTo(null)
    }

    @Test
    fun rejectsPemBundleWithoutImportingAnEntry() = setup(object {
        val runner = isolatedRunner()
    }) {
        input.writeText(bundle)
    } exercise {
        runner.buildAndFail()
    } verify { failure ->
        failure.output.contains("Expected one X.509 certificate").assertIsEqualTo(true, failure.output)
        entry().assertIsEqualTo(null)
    }

    @Test
    fun missingStoreFailsWithoutCreatingOne() = setup(object {
        val runner = isolatedRunner()
    }) {
        input.writeBytes(original)
        check(store.delete())
    } exercise {
        runner.buildAndFail()
    } verify { failure ->
        failure.output.contains("Cannot read trust store").assertIsEqualTo(true, failure.output)
        store.exists().assertIsEqualTo(false)
    }

    @Test
    fun rejectsMalformedSuffixWithoutImportingValidPrefix() = setup(object {
        val runner = isolatedRunner()
    }) {
        input.writeBytes(original + "garbage".toByteArray())
    } exercise {
        runner.buildAndFail()
    } verify { failure ->
        failure.output.contains("Expected one X.509 certificate").assertIsEqualTo(true, failure.output)
        entry().assertIsEqualTo(null)
    }

    // A synthetic warning added at configuration time keeps these tests independent of any particular production warning.
    private fun GradleRunner.withSyntheticWarning(warningsAsErrors: Boolean?) = apply {
        buildFile.writeText(
            "@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)\n" + buildFile.readText() +
                """

                tasks.installCert {
                    ${warningsAsErrors?.let { "warningsAsErrors.set($it)" } ?: ""}
                    configurationWarnings.add("Synthetic warning")
                }
                """.trimIndent(),
        )
    }

    /** What a caller can redirect separately. TestKit's own output merges the streams. */
    private data class Streams(val stdout: String, val stderr: String)

    private fun GradleRunner.buildCapturingStreams(): Streams {
        val stdout = StringWriter()
        val stderr = StringWriter()
        forwardStdOutput(stdout).forwardStdError(stderr).build()
        return Streams("$stdout", "$stderr")
    }

    @Test
    fun byDefaultInstallationProceedsAndWarnsOnStdout() = setup(object {
        val runner = isolatedRunner().withSyntheticWarning(warningsAsErrors = null)
    }) {
        input.writeBytes(original)
    } exercise {
        runner.buildCapturingStreams()
    } verify { normal ->
        normal.stdout.lines().filter { "Synthetic warning" in it }.assertIsEqualTo(listOf("WARNING: Synthetic warning"), normal.stdout)
        normal.stderr.assertIsEqualTo("")
        entry().assertIsEqualTo(certificate(original))
    }

    @Test
    fun quietInstallationProceedsAndWarnsOnlyOnStderr() = setup(object {
        val runner = isolatedRunner().withSyntheticWarning(warningsAsErrors = null)
    }) {
        input.writeBytes(original)
    } exercise {
        runner.withArguments(runner.arguments + "-q").buildCapturingStreams()
    } verify { quiet ->
        quiet.assertIsEqualTo(Streams(stdout = "", stderr = "WARNING: Synthetic warning\n"))
        entry().assertIsEqualTo(certificate(original))
    }

    @Test
    fun warningsFailBeforeImportingWhenWarningsAreErrors() = setup(object {
        val runner = isolatedRunner().withSyntheticWarning(warningsAsErrors = true)
    }) {
        input.writeBytes(original)
    } exercise {
        runner.buildAndFail()
    } verify { result ->
        result.output.contains("WARNING: Synthetic warning").assertIsEqualTo(true, result.output)
        result.output.contains("Warnings escalated to errors because warningsAsErrors is enabled: Synthetic warning").assertIsEqualTo(true, result.output)
        entry().assertIsEqualTo(null)
    }

    @Test
    fun freezingTheDefaultFailsBeforeInstallationWithWarningsAsErrors() = assertStrictImportStops("verifyInstallation.finalizeValue()")

    @Test
    fun readingTheDefaultBeforePinningLegacyImportFailsBeforeInstallationWithWarningsAsErrors() = assertStrictImportStops(
        """
        verifyInstallation.get()
        verifyInstallation.set(false)
        """.trimIndent(),
    )

    private fun assertStrictImportStops(configuration: String) = setup(object {
        val runner = isolatedRunner(verify = null)
    }) {
        buildFile.appendText(
            """

            tasks.installCert {
                $configuration
                warningsAsErrors.set(true)
            }
            """.trimIndent(),
        )
        input.writeText(bundle)
    } exercise {
        runner.buildAndFail()
    } verify { result ->
        result.output.contains("Warnings escalated to errors because warningsAsErrors is enabled:").assertIsEqualTo(true, result.output)
        result.output.lines().count { it.startsWith("WARNING: ") && "verifyInstallation" in it }.assertIsEqualTo(1, result.output)
        entry().assertIsEqualTo(null)
    }

    @Test
    fun explicitLegacyImportAcceptsBundlesWithoutWarningEvenWhenWarningsAreErrors() = setup(object {
        val runner = isolatedRunner(verify = false).apply { buildFile.appendText("\ntasks.installCert { warningsAsErrors.set(true) }\n") }
    }) {
        input.writeText(bundle)
    } exercise {
        runner.build()
    } verify {
        entry().assertIsEqualTo(certificate(original))
    }

    @Test
    fun willEmitErrorWhenNoJdkSelected() = setup(object {
        val runner = isolatedRunner(verify = false, jdkSelector = null)
    }) exercise {
        runner.buildAndFail()
    } verify { result ->
        result.output.contains("property 'jdkSelector' doesn't have a configured value")
            .assertIsEqualTo(true, result.output)
    }

    @Test
    fun willEmitErrorWhenNoCertificateSelected() = setup(object {
        val runner = isolatedRunner(verify = false, certificatePath = null)
    }) exercise {
        runner.buildAndFail()
    } verify { result ->
        result.output.contains("property 'certificatePath' doesn't have a configured value")
            .assertIsEqualTo(true, result.output)
    }
}
