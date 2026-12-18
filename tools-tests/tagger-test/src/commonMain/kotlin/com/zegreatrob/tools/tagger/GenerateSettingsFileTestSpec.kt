@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.tagger.json.decodeTaggerFile
import com.zegreatrob.tools.tagger.json.runtimeDefaultConfig
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface GenerateSettingsFileTestSpec {
    private val taggerFile get() = "$projectDir/.tagger"

    var projectDir: String

    @BeforeTest
    fun setUpProjectDir() {
        projectDir = createTempDirectory()
    }

    @AfterTest
    fun deleteProjectDir() {
        removeDirectory(projectDir)
    }

    fun execute(file: String? = null, merge: Boolean? = null): TestResult

    val prettyJson
        get() = Json {
            prettyPrint = true
            encodeDefaults = true
        }

    private val defaultSettings get() = prettyJson.encodeToJsonElement(TaggerConfig.serializer(), runtimeDefaultConfig).jsonObject

    private fun parse(contents: String?) = contents?.let { Json.parseToJsonElement(it).jsonObject }

    private fun JsonObject.schemaFileName() = get("\$schema")?.jsonPrimitive?.content?.substringAfterLast('/')

    @Test
    fun willGenerateSettingsFileToStandardOutByDefault() = setup(object {
    }) exercise {
        execute()
    } verify { result ->
        val settings = parse(result.assertIsOfType<TestResult.Success>().message)
        settings?.schemaFileName().assertIsEqualTo("tagger.schema.json")
        settings?.keys?.first().assertIsEqualTo("\$schema")
        settings?.let { JsonObject(it - "\$schema") }.assertIsEqualTo(defaultSettings)
    }

    @Test
    fun willGenerateSettingsFileFileWithArgument() = setup(object {
    }) exercise {
        execute(file = "")
    } verify { result ->
        result.assertIsEqualTo(TestResult.Success("Saved to .tagger"))
        readFromFile(taggerFile)
            ?.let(::decodeTaggerFile)
            .assertIsEqualTo(runtimeDefaultConfig)
    }

    @Test
    fun willGenerateSettingsFileFileWithArgumentAtSpecifiedLocation() = setup(object {
        val fileName = "tagger-settings.json"
    }) exercise {
        execute(file = fileName)
    } verify { result ->
        result.assertIsEqualTo(TestResult.Success("Saved to $fileName"))
        readFromFile("$projectDir/$fileName")
            ?.let(::decodeTaggerFile)
            .assertIsEqualTo(runtimeDefaultConfig)
    }

    @Test
    fun sharedFileReferencesSharedSchema() = setup(object {
    }) exercise {
        execute(file = ".zgt")
    } verify {
        parse(readFromFile("$projectDir/.zgt"))
            ?.schemaFileName()
            .assertIsEqualTo("ze-great-tools.schema.json")
    }

    @Test
    fun willNotWriteTaggerSettingsIntoDiggerFile() = setup(object {
    }) exercise {
        execute(file = ".digger")
    } verify { result ->
        result.assertIsEqualTo(
            TestResult.Failure(
                ".digger holds Digger settings; write Tagger settings to .tagger or a shared file (.ze-great-tools, .zegreattools, or .zgt).",
            ),
        )
        readFromFile("$projectDir/.digger").assertIsEqualTo(null)
    }

    @Test
    fun whenFileAlreadyExistsWillNotGenerateSettingsFileFileWithArgument() = setup(object {
    }) {
        "Something already here".writeToFile(taggerFile)
    } exercise {
        execute(file = "")
    } verify { result ->
        result.assertIsEqualTo(TestResult.Failure("File already exists."))
    }

    @Test
    fun givenMergeArgumentWithFileArgumentWillWriteMergedSettingsToExistingFile() = setup(object {
        val config = TaggerConfig(
            releaseBranch = "jim",
            implicitPatch = false,
            userName = "jimbo",
        )
    }) {
        Json.encodeToString(config).writeToFile(taggerFile)
    } exercise {
        execute(file = "", merge = true)
    } verify { result ->
        result.assertIsOfType<TestResult.Success>()
        readFromFile(taggerFile)
            ?.let(::decodeTaggerFile)
            .assertIsEqualTo(
                runtimeDefaultConfig.copy(
                    releaseBranch = config.releaseBranch,
                    implicitPatch = config.implicitPatch,
                    userName = config.userName,
                ),
            )
    }

    @Test
    fun givenMergeArgumentWillMergeExistingFileIntoOutput() = setup(object {
        val config = TaggerConfig(
            releaseBranch = "jim",
            implicitPatch = false,
            userName = "jimbo",
        )
    }) {
        Json.encodeToString(config).writeToFile(taggerFile)
    } exercise {
        execute(merge = true)
    } verify { result ->
        decodeTaggerFile(result.assertIsOfType<TestResult.Success>().message)
            .assertIsEqualTo(
                runtimeDefaultConfig.copy(
                    releaseBranch = config.releaseBranch,
                    implicitPatch = config.implicitPatch,
                    userName = config.userName,
                ),
            )
    }

    @Test
    fun givenMergeArgumentWillKeepSchemaReferenceUnknownKeysAndKeyOrder() = setup(object {
        val existing = JsonObject(
            mapOf(
                "\$schema" to JsonPrimitive("https://example.com/schemas/tagger.schema.json"),
                "releaseBranch" to JsonPrimitive("jim"),
                "disableDetached" to JsonPrimitive(true),
            ),
        )
    }) {
        Json.encodeToString(existing).writeToFile(taggerFile)
    } exercise {
        execute(merge = true)
    } verify { result ->
        val merged = parse(result.assertIsOfType<TestResult.Success>().message)
        merged.assertIsEqualTo(JsonObject(existing + defaultSettings.filterKeys { it !in existing }))
        merged?.keys?.toList()
            .assertIsEqualTo(existing.keys.toList() + defaultSettings.keys.filterNot { it in existing })
    }

    @Test
    fun givenMergeArgumentWithMalformedFileWillReportFile() = setup(object {
    }) {
        """{"releaseBranch": "jim", invalid}""".writeToFile(taggerFile)
    } exercise {
        execute(merge = true)
    } verify { result ->
        result.assertIsOfType<TestResult.Failure>()
            .reason
            .startsWith("Failed to parse .tagger file: ")
            .assertIsEqualTo(true, "$result")
    }
}
