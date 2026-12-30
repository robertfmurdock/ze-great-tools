package com.zegreatrob.tools.tagger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.tagger.TagTestSpec
import com.zegreatrob.tools.tagger.TestResult
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import kotlinx.serialization.json.Json
import kotlin.test.Test

class TagCommandConfigFileTest : TagTestSpec {

    override lateinit var projectDir: String

    private val taggerFile get() = "$projectDir/.tagger"
    override val addFileNames: Set<String> = emptySet()
    private val baseArguments: List<String> = listOf("-q", "tag")

    override fun configureWithDefaults() {
        val config = TaggerConfig(releaseBranch = "master")
        Json.encodeToString(config)
            .writeToFile(taggerFile)
    }

    override fun configureWithOverrides(
        releaseBranch: String?,
        userName: String?,
        userEmail: String?,
        warningsAsErrors: Boolean?,
        allowDetachedHead: Boolean?,
        pushScope: String?,
        failOnTagConflict: Boolean?,
        provenance: String?,
    ) {
        val config = TaggerConfig(
            releaseBranch = releaseBranch,
            pushScope = pushScope,
            failOnTagConflict = failOnTagConflict,
            provenance = provenance,
            userName = userName,
            userEmail = userEmail,
            warningsAsErrors = warningsAsErrors,
            allowDetachedHead = allowDetachedHead,
        )
        Json.encodeToString(config)
            .writeToFile(taggerFile)
    }

    @Test
    fun taggerFileIsReadFromTargetRepository() = setup(object {
        val runDirectory = createTempDirectory()
    }) {
        configureWithDefaults()
        initializeGitRepo(listOf("initial"))
    } exercise {
        cli().test(
            listOf("-q", "tag", "--version=1.0.0", "--dry-run=true", "--provenance=disabled", projectDir),
            envvars = mapOf("PWD" to runDirectory),
        )
    } verifyAnd { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
    } teardown {
        removeDirectory(runDirectory)
    }

    override fun calculate(): TestResult {
        val result = cli().test(listOf("-q", "calculate-version", projectDir))
        return if (result.statusCode == 0) TestResult.Success(result.output) else TestResult.Failure(result.output)
    }

    private var injectedWarnings = emptyList<String>()

    override fun injectWarning(message: String) {
        injectedWarnings = injectedWarnings + message
    }

    override fun execute(version: String): TestResult {
        val test = cli(Tag(injectedWarnings))
            .test(baseArguments + "--version=$version", envvars = mapOf("PWD" to projectDir))
        return if (test.statusCode == 0) {
            test
                .output
                .trim()
                .let { TestResult.Success(it) }
        } else {
            TestResult.Failure(test.output.trim())
        }
    }
}
