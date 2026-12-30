package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.tagger.CalculateVersionConventionFileTestSpec
import com.zegreatrob.tools.tagger.CalculateVersionTaggerFileTestSpec
import com.zegreatrob.tools.tagger.TestResult
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlin.test.Test

@ExperimentalSerializationApi
class CalculateVersionCommandConfigFileTest :
    CalculateVersionConventionFileTestSpec,
    CalculateVersionTaggerFileTestSpec {

    override lateinit var projectDir: String

    private val taggerFile get() = "$projectDir/.tagger"
    override val addFileNames: Set<String> get() = setOf(taggerFile.split("/").last())
    private var baseArguments: List<String> = listOf("-q", "calculate-version")

    override fun configureWithDefaults() {
        baseArguments = listOf("-q", "calculate-version")
        val config = TaggerConfig(releaseBranch = "master")
        Json.encodeToString(config)
            .writeToFile(taggerFile)
    }

    override fun configureWithRawTaggerConfig(contents: String) {
        contents.writeToFile(taggerFile)
    }

    @Test
    fun taggerFileIsReadFromTargetRepository() = setup(object {
        val runDirectory = createTempDirectory()
    }) {
        configureWithOverrides(minorRegex = "feat:")
        initializeGitRepo(listOf("initial", "feat: improve login"), initialTag = "1.2.3")
    } exercise {
        cli().test(listOf("-q", "calculate-version", projectDir), envvars = mapOf("PWD" to runDirectory))
    } verifyAnd { result ->
        result.stdout.trim().assertIsEqualTo("1.3.0", result.output)
    } teardown {
        removeDirectory(runDirectory)
    }

    @Test
    fun taggerFileInRunDirectoryDoesNotConfigureOtherRepository() = setup(object {
        val runDirectory = createTempDirectory()
    }) {
        configureWithDefaults()
        initializeGitRepo(listOf("initial", "feat: improve login"), initialTag = "1.2.3")
        """{"minorRegex":"feat:"}""".writeToFile("$runDirectory/.tagger")
    } exercise {
        cli().test(listOf("-q", "calculate-version", projectDir), envvars = mapOf("PWD" to runDirectory))
    } verifyAnd { result ->
        result.stdout.trim().assertIsEqualTo("1.2.4", result.output)
    } teardown {
        removeDirectory(runDirectory)
    }

    override fun configureWithOverrides(
        implicitPatch: Boolean?,
        allowDetachedHead: Boolean?,
        majorRegex: String?,
        minorRegex: String?,
        patchRegex: String?,
        versionRegex: String?,
        noneRegex: String?,
        forceSnapshot: Boolean?,
        warningsAsErrors: Boolean?,
        showCommands: Boolean?,
        provenance: String?,
    ) {
        val baseFlags = if (showCommands == true) listOf("--show-commands", "-q") else listOf("-q")
        baseArguments = baseFlags + listOf("calculate-version")
        val config = TaggerConfig(
            releaseBranch = "master",
            implicitPatch = implicitPatch,
            allowDetachedHead = allowDetachedHead,
            majorRegex = majorRegex,
            minorRegex = minorRegex,
            patchRegex = patchRegex,
            noneRegex = noneRegex,
            versionRegex = versionRegex,
            forceSnapshot = forceSnapshot,
            warningsAsErrors = warningsAsErrors,
            provenance = provenance,
        )
        Json.encodeToString(config)
            .writeToFile(taggerFile)
    }

    private var injectedWarnings = emptyList<String>()

    override fun injectWarning(message: String) {
        injectedWarnings = injectedWarnings + message
    }

    override fun execute(): TestResult {
        val test = cli(calculateVersion = CalculateVersion(injectedWarnings))
            .test(baseArguments, envvars = mapOf("PWD" to projectDir))
        return if (test.statusCode == 0) {
            val stderr = test.stderr.trim()
            val lines = stderr.lines().filter { it.isNotBlank() }
            val (snapshotLines, warningLines) = lines.partition { !it.startsWith("⚠️") }
            TestResult.Success(
                message = test.stdout.trim(),
                details = snapshotLines.joinToString("\n"),
                warnings = warningLines,
            )
        } else {
            TestResult.Failure(test.output.trim())
        }
    }
}
