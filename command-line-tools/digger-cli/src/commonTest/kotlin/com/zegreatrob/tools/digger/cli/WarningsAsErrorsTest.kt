package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.removeDirectory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

// A synthetic warning keeps these escalation checks independent of any real warning Digger raises today.
private const val SYNTHETIC = "synthetic warning for escalation"

class WarningsAsErrorsTest {
    private lateinit var projectDir: String
    private val outputFile get() = "$projectDir/report.json"

    @BeforeTest
    fun prepare() {
        projectDir = createTempDirectory()
        initializeGitRepo(directory = projectDir, remoteUrl = null, addFileNames = emptySet(), commits = listOf("first"))
    }

    @AfterTest
    fun cleanup() = removeDirectory(projectDir)

    private fun run(vararg extra: String, command: String = "current-contribution-data") = cli(injectedWarnings = listOf(SYNTHETIC))
        .test(listOf(command, projectDir, "--output-file=$outputFile", "--no-require-fresh-tags") + extra)

    @Test
    fun byDefaultTheWarningIsPrintedAndTheReportIsWritten() = setup(object {}) exercise {
        run()
    } verify { result ->
        result.statusCode.assertIsEqualTo(0, result.output)
        result.stderr.lines().contains("WARNING: $SYNTHETIC").assertIsEqualTo(true, result.stderr)
        (readFromFile(outputFile) != null).assertIsEqualTo(true)
    }

    @Test
    fun flagFailsTheTextReportWithoutWritingIt() = setup(object {}) exercise {
        run("--warnings-as-errors=true")
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        result.stderr.contains("Warnings escalated to errors because warningsAsErrors is enabled: $SYNTHETIC").assertIsEqualTo(true, result.stderr)
        readFromFile(outputFile).assertIsEqualTo(null)
    }

    @Test
    fun flagFailsTheJsonReportWithAStructuredErrorAndNoData() = setup(object {}) exercise {
        run("--warnings-as-errors=true", "--format=json")
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        val response = Json.parseToJsonElement(result.stdout).jsonObject
        response["status"]?.jsonPrimitive?.content.assertIsEqualTo("error")
        response["code"]?.jsonPrimitive?.content.assertIsEqualTo("WARNINGS_AS_ERRORS")
        response["error"]?.jsonPrimitive?.content?.contains(SYNTHETIC).assertIsEqualTo(true, result.stdout)
        response["data"].assertIsEqualTo(null)
    }

    @Test
    fun settingsFileEnablesEscalationAndAnExplicitFalseFlagOverridesIt() = setup(object {}) {
        """{"warningsAsErrors":true}""".writeToFile("$projectDir/.digger")
    } exercise {
        run() to run("--warnings-as-errors=false")
    } verify { (fromFile, overridden) ->
        fromFile.statusCode.assertIsEqualTo(1, fromFile.output)
        fromFile.stderr.contains("Warnings escalated to errors because warningsAsErrors is enabled: $SYNTHETIC").assertIsEqualTo(true, fromFile.stderr)
        overridden.statusCode.assertIsEqualTo(0, overridden.output)
    }

    @Test
    fun allContributionDataEscalatesThroughTheSameChannel() = setup(object {}) exercise {
        run("--warnings-as-errors=true", command = "all-contribution-data")
    } verify { result ->
        result.statusCode.assertIsEqualTo(1, result.output)
        result.stderr.contains("Warnings escalated to errors because warningsAsErrors is enabled: $SYNTHETIC").assertIsEqualTo(true, result.stderr)
    }
}
