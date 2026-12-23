package com.zegreatrob.tools.certifier

import com.zegreatrob.tools.InternalToolsApi
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.model.ObjectFactory
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject

@Suppress("unused")
@UntrackedTask(because = "The selected JDK trust store can change outside Gradle")
abstract class InstallCertificate
@Inject
constructor(
    private val objectFactory: ObjectFactory,
    private val javaToolchainService: JavaToolchainService,
) : DefaultTask() {
    @get:Inject
    abstract val execOperations: ExecOperations

    @Input
    val jdkSelector = objectFactory.property(String::class.java)

    @Input
    val certificatePath = objectFactory.property(String::class.java)

    @Input
    val verifyInstallation = objectFactory.property(Boolean::class.java).convention(false)

    @Input
    val warningsAsErrors = objectFactory.property(Boolean::class.java).convention(false)

    private val directory = project.layout.projectDirectory

    /** Not a supported API. Warnings decided at configuration time, reported before any import. */
    @InternalToolsApi
    @Internal
    val configurationWarnings = objectFactory.listProperty(String::class.java).convention(emptyList())

    private val warnings = mutableListOf<String>()

    private fun warn(message: String) {
        val line = "WARNING: $message"
        // Quiet runs hide warn. Error is the level Gradle sends to stderr, which keeps stdout for the result.
        if (logger.isWarnEnabled) logger.warn(line) else logger.error(line)
        warnings += message
    }

    @TaskAction
    fun installCertificate() {
        configurationWarnings.get().forEach(::warn)
        failOnEscalatedWarnings()
        val cert = certificatePath.get()
        val home = resolveHome()
        val keytool = home.resolve("bin/keytool").absolutePath
        if (verifyInstallation.get()) {
            val installer = VerifiedInstallation(home, cert)
            logger.lifecycle(
                installer.install(directory.file(cert).asFile) { bytes ->
                    executeKeytool(keytool, cert, bytes).exitCode
                },
            )
        } else {
            validateResult(executeKeytool(keytool, cert))
        }
    }

    private fun failOnEscalatedWarnings() {
        if (warningsAsErrors.get() && warnings.isNotEmpty()) {
            throw GradleException("Warnings escalated to errors because warningsAsErrors is enabled: ${warnings.joinToString("; ")}")
        }
    }

    private fun resolveHome(): File {
        val javaLauncher = javaToolchainService.launcherFor { spec ->
            spec.getLanguageVersion().set(JavaLanguageVersion.of(jdkSelector.get()))
        }
        val javaHome = javaLauncher.get().metadata.installationPath
        return javaHome.asFile
    }

    private fun executeKeytool(keytoolPath: String, cert: String, bytes: ByteArray? = null): ExecutionOutput {
        val outStream = ByteArrayOutputStream()
        val result = execOperations.exec { spec ->
            spec.commandLine(keytoolPath, "-importcert", "-alias", cert, "-cacerts", "-storepass:env", "CERTIFIER_STORE_PASSWORD", "-noprompt")
            spec.environment("CERTIFIER_STORE_PASSWORD", DEFAULT_STORE_PASSWORD)
            if (bytes == null) spec.args("-file", cert) else spec.standardInput = bytes.inputStream()
            spec.standardOutput = outStream
            spec.errorOutput = outStream
            spec.isIgnoreExitValue = true
        }
        return ExecutionOutput(result.exitValue, outStream.toString())
    }

    private fun validateResult(output: ExecutionOutput) {
        if (output.exitCode != 0 && !output.text.contains("already exists")) {
            throw Exception("Unexpected error.\n${output.text}")
        }
    }

    private data class ExecutionOutput(val exitCode: Int, val text: String)
}
