@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.conventions.ConventionTool
import com.zegreatrob.tools.conventions.settingsFile
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.tagger.json.runtimeDefaultConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test

interface CalculateVersionTaggerFileTestSpec : CalculateVersionTestSpec {
    fun configureWithRawTaggerConfig(contents: String)

    @Test
    fun reportsErrorForInvalidTaggerFile() = setup(object {
        val invalidJson = """
            {
              "releaseBranch": "master",
              invalid
            }
        """.trimIndent()
    }) {
        configureWithRawTaggerConfig(invalidJson)
        initializeGitRepo(
            commits = listOf("init", "[patch] commit 1"),
            initialTag = "1.0.0",
        )
    } exercise {
        execute()
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().run {
            reason.contains("Failed to parse .tagger file")
                .assertIsEqualTo(true, "Expected parse error. Output:\n$reason")
        }
    }

    @Test
    fun taggerFileMayReferenceItsSchema() = setup(object {
        val taggerFile = """
            {
              "${'$'}schema": "https://raw.githubusercontent.com/robertfmurdock/ze-great-tools/main/schemas/tagger.schema.json",
              "releaseBranch": "master",
              "minorRegex": "feat:"
            }
        """.trimIndent()
    }) {
        configureWithRawTaggerConfig(taggerFile)
        initializeGitRepo(commits = listOf("init", "feat: improve login"), initialTag = "1.0.0")
    } exercise {
        execute()
    } verify { result ->
        result.assertIsOfType<TestResult.Success>().message
            .assertIsEqualTo("1.1.0")
    }

    @Test
    fun generatedTaggerFileIsReadWithItsSchemaReference() = setup(object {
        val defaults = Json { encodeDefaults = true }
            .encodeToJsonElement(TaggerConfig.serializer(), runtimeDefaultConfig)
            .jsonObject
        val generated = ConventionTool.TAGGER.settingsFile(".tagger", defaults, null, merge = false, version = "3.12.0")
        val taggerFile = Json.encodeToString(generated + ("releaseBranch" to JsonPrimitive("master")))
    }) {
        configureWithRawTaggerConfig(taggerFile)
        initializeGitRepo(commits = listOf("init", "[minor] improve login"), initialTag = "1.0.0")
    } exercise {
        execute()
    } verify { result ->
        result.assertIsOfType<TestResult.Success>().message
            .assertIsEqualTo("1.1.0")
    }

    @Test
    fun taggerFileWithUnknownKeyIsRejected() = setup(object {
        val taggerFile = """{"${'$'}schema": "tagger.schema.json", "releaseBranch": "master", "relaseBranch": "main"}"""
    }) {
        configureWithRawTaggerConfig(taggerFile)
        initializeGitRepo(commits = listOf("init", "[patch] commit 1"), initialTag = "1.0.0")
    } exercise {
        execute()
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>().reason.let { reason ->
            (reason.contains("Failed to parse .tagger file") && reason.contains("relaseBranch"))
                .assertIsEqualTo(true, "Expected parse error naming the unknown key. Output:\n$reason")
        }
    }
}
