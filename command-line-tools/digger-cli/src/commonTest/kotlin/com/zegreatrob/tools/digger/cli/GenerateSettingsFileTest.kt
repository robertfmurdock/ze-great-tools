@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.diggerDefaultConfig
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class GenerateSettingsFileTest {

    private lateinit var projectDir: String
    private val diggerFile get() = "$projectDir/.digger"
    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }
    private val lenientJson = Json { ignoreUnknownKeys = true }
    private val defaultSettings get() = prettyJson.encodeToJsonElement(diggerDefaultConfig).jsonObject

    @BeforeTest
    fun setUpProjectDir() {
        projectDir = createTempDirectory()
    }

    @AfterTest
    fun deleteProjectDir() {
        removeDirectory(projectDir)
    }

    private fun generate(vararg options: String): CliktCommandTestResult = cli()
        .test(listOf("generate-settings-file") + options, envvars = mapOf("PWD" to projectDir))

    private fun readSettings(path: String) = readFromFile(path)?.let { Json.parseToJsonElement(it).jsonObject }

    private fun JsonObject.schemaFileName() = get("\$schema")?.jsonPrimitive?.content?.substringAfterLast('/')

    private fun JsonObject.withoutSchema() = JsonObject(filterKeys { it != "\$schema" })

    @Test
    fun printsDefaultSettingsToStandardOutByDefault() = setup(object {
    }) exercise {
        generate()
    } verify { result ->
        result.statusCode.assertIsEqualTo(0)
        val settings = Json.parseToJsonElement(result.output).jsonObject
        settings.schemaFileName().assertIsEqualTo("digger.schema.json")
        settings.withoutSchema().assertIsEqualTo(defaultSettings)
        readFromFile(diggerFile).assertIsEqualTo(null)
    }

    @Test
    fun fileOptionWithoutValueWritesDiggerFileInWorkingDirectory() = setup(object {
    }) exercise {
        generate("--file")
    } verify { result ->
        result.output.trim().assertIsEqualTo("Saved to .digger")
        readFromFile(diggerFile)
            ?.let { lenientJson.decodeFromString<DiggerConfig>(it) }
            .assertIsEqualTo(diggerDefaultConfig)
    }

    @Test
    fun emptyFileOptionWritesDiggerFileInWorkingDirectory() = setup(object {
    }) exercise {
        generate("--file=")
    } verify { result ->
        result.output.trim().assertIsEqualTo("Saved to .digger")
        readSettings(diggerFile)?.withoutSchema().assertIsEqualTo(defaultSettings)
    }

    @Test
    fun fileOptionWithValueWritesThatFile() = setup(object {
        val fileName = ".zgt"
    }) exercise {
        generate("--file=$fileName")
    } verify { result ->
        result.output.trim().assertIsEqualTo("Saved to $fileName")
        val settings = readSettings("$projectDir/$fileName")
        settings?.schemaFileName().assertIsEqualTo("ze-great-tools.schema.json")
        settings?.withoutSchema().assertIsEqualTo(defaultSettings)
    }

    @Test
    fun refusesToWriteDiggerSettingsIntoTaggerFile() = setup(object {
    }) exercise {
        generate("--file=.tagger")
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        result.stderr.contains(".tagger holds Tagger settings").assertIsEqualTo(true, result.stderr)
        readFromFile("$projectDir/.tagger").assertIsEqualTo(null)
    }

    @Test
    fun whenFileAlreadyExistsRefusesToOverwriteIt() = setup(object {
        val existing = "Something already here"
    }) {
        existing.writeToFile(diggerFile)
    } exercise {
        generate("--file")
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        result.stderr.trim().assertIsEqualTo("File already exists.")
        readFromFile(diggerFile).assertIsEqualTo(existing)
    }

    @Test
    fun mergeKeepsExistingValuesAndReplacesNullsWithDefaults() = setup(object {
        val existing = DiggerConfig(minorRegex = "feat:", label = "my-team")
    }) {
        prettyJson.encodeToString(existing).writeToFile(diggerFile)
    } exercise {
        generate("--merge=true")
    } verify { result ->
        lenientJson.decodeFromString<DiggerConfig>(result.output)
            .assertIsEqualTo(diggerDefaultConfig.copy(minorRegex = existing.minorRegex, label = existing.label))
    }

    @Test
    fun mergeOptionWithoutValueMerges() = setup(object {
    }) {
        """{"label": "my-team"}""".writeToFile(diggerFile)
    } exercise {
        generate("--file", "--merge")
    } verify { result ->
        result.output.trim().assertIsEqualTo("Saved to .digger")
        readFromFile(diggerFile)
            ?.let { lenientJson.decodeFromString<DiggerConfig>(it) }
            ?.label
            .assertIsEqualTo("my-team")
    }

    @Test
    fun mergeIntoFileKeepsKeysDiggerDoesNotKnow() = setup(object {
        val sharedFile = "$projectDir/.zgt"
        val existing = JsonObject(
            mapOf(
                "\$schema" to JsonPrimitive("https://example.com/ze-great-tools.schema.json"),
                "releaseBranch" to JsonPrimitive("main"),
                "majorRegex" to JsonPrimitive("BREAKING"),
            ),
        )
    }) {
        Json.encodeToString(existing).writeToFile(sharedFile)
    } exercise {
        generate("--file=.zgt", "--merge=true")
    } verify { result ->
        result.output.trim().assertIsEqualTo("Saved to .zgt")
        val merged = readSettings(sharedFile)
        merged.assertIsEqualTo(JsonObject(existing + defaultSettings.filterKeys { it !in existing }))
        merged?.keys?.toList()
            .assertIsEqualTo(existing.keys.toList() + defaultSettings.keys.filterNot { it in existing })
    }

    @Test
    fun emptyExistingFileIsTreatedAsAbsentSoShellRedirectionWorks() = setup(object {
    }) {
        "".writeToFile(diggerFile)
    } exercise {
        generate()
    } verify { result ->
        result.statusCode.assertIsEqualTo(0)
        lenientJson.decodeFromString<DiggerConfig>(result.output)
            .assertIsEqualTo(diggerDefaultConfig)
    }

    @Test
    fun mergeWithMalformedFileReportsFileAndLeavesItUnchanged() = setup(object {
        val existing = """{"minorRegex": "feat:", invalid}"""
    }) {
        existing.writeToFile(diggerFile)
    } exercise {
        generate("--file", "--merge=true")
    } verify { result ->
        result.statusCode.assertIsEqualTo(1)
        result.stderr.startsWith("Failed to parse .digger file")
            .assertIsEqualTo(true, "stderr:\n${result.stderr}")
        readFromFile(diggerFile).assertIsEqualTo(existing)
    }

    @Test
    fun helpExplainsCommandAndOptions() = setup(object {
    }) exercise {
        cli().test("generate-settings-file --help")
    } verify { result ->
        listOf(".digger", "--file", "--merge", "preserv")
            .filterNot { result.output.contains(it) }
            .assertIsEqualTo(emptyList(), "Help output:\n${result.output}")
    }
}
