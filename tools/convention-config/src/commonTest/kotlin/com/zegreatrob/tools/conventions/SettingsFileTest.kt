@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.conventions

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

private const val RELEASES = "https://github.com/robertfmurdock/ze-great-tools/releases"
private const val RAW = "https://raw.githubusercontent.com/robertfmurdock/ze-great-tools"

class SettingsFileTest {

    private val defaults = JsonObject(
        mapOf(
            "majorRegex" to JsonPrimitive("\\[major\\]"),
            "storyIdRegex" to JsonPrimitive("(?<storyId>.*)"),
            "label" to JsonNull,
        ),
    )

    private fun generate(
        fileName: String = ".digger",
        tool: ConventionTool = ConventionTool.DIGGER,
        existing: String? = null,
        merge: Boolean = false,
        version: String = "3.12.0",
    ) = tool.settingsFile(fileName, defaults, existing, merge, version)

    private fun mergeOver(existing: JsonObject, fileName: String = ".digger") = generate(fileName, existing = Json.encodeToString(existing), merge = true)

    private fun JsonObject.schema() = get("\$schema")?.jsonPrimitive?.content

    private fun schemaOnly(url: String) = JsonObject(mapOf("\$schema" to JsonPrimitive(url)))

    @Test
    fun newFileHoldsDefaultsAfterPinnedSchemaReference() = setup(object {
    }) exercise {
        generate()
    } verify { result ->
        result.assertIsEqualTo(
            JsonObject(mapOf("\$schema" to JsonPrimitive("$RELEASES/download/3.12.0/digger.schema.json")) + defaults),
        )
        result.keys.first().assertIsEqualTo("\$schema")
    }

    @Test
    fun developmentVersionReferencesLatestRelease() = setup(object {
    }) exercise {
        listOf("3.12.0-SNAPSHOT", "unspecified").map { generate(version = it).schema() }
    } verify { schemas ->
        schemas.assertIsEqualTo(List(2) { "$RELEASES/latest/download/digger.schema.json" })
    }

    @Test
    fun sharedFileNamesReferenceSharedSchema() = setup(object {
    }) exercise {
        sharedConventionFileNames.map { generate(fileName = it).schema() }
    } verify { schemas ->
        schemas.assertIsEqualTo(List(3) { "$RELEASES/download/3.12.0/$SHARED_SCHEMA_FILE_NAME" })
    }

    @Test
    fun customFileNameWithOnlyOwnSettingsReferencesOwnSchema() = setup(object {
    }) exercise {
        generate(fileName = "config/settings.json").schema()
    } verify { schema ->
        schema.assertIsEqualTo("$RELEASES/download/3.12.0/digger.schema.json")
    }

    @Test
    fun mergeKeepsExistingValuesKeysAndOrderAndFillsMissingOrNullDefaults() = setup(object {
        val existing = JsonObject(
            mapOf(
                "label" to JsonPrimitive("my-team"),
                "releaseBranch" to JsonPrimitive("main"),
                "majorRegex" to JsonNull,
            ),
        )
    }) exercise {
        mergeOver(existing, fileName = ".zgt")
    } verify { result ->
        result.assertIsEqualTo(
            JsonObject(
                mapOf(
                    "\$schema" to JsonPrimitive("$RELEASES/download/3.12.0/$SHARED_SCHEMA_FILE_NAME"),
                    "label" to JsonPrimitive("my-team"),
                    "releaseBranch" to JsonPrimitive("main"),
                    "majorRegex" to JsonPrimitive("\\[major\\]"),
                    "storyIdRegex" to JsonPrimitive("(?<storyId>.*)"),
                ),
            ),
        )
        result.keys.toList().assertIsEqualTo(listOf("\$schema", "label", "releaseBranch", "majorRegex", "storyIdRegex"))
    }

    @Test
    fun mergeUpgradesOtherToolSchemaToSharedSchemaWhenFileHoldsBothToolsSettings() = setup(object {
        val existing = JsonObject(
            mapOf(
                "\$schema" to JsonPrimitive("$RELEASES/latest/download/tagger.schema.json"),
                "releaseBranch" to JsonPrimitive("main"),
            ),
        )
    }) exercise {
        mergeOver(existing, fileName = "settings.json").schema()
    } verify { schema ->
        schema.assertIsEqualTo("$RELEASES/latest/download/$SHARED_SCHEMA_FILE_NAME")
    }

    @Test
    fun mergeBumpsPinnedReleaseReference() = setup(object {
    }) exercise {
        mergeOver(schemaOnly("$RELEASES/download/3.11.0/digger.schema.json")).schema()
    } verify { schema ->
        schema.assertIsEqualTo("$RELEASES/download/3.12.0/digger.schema.json")
    }

    @Test
    fun mergeBumpsPinnedRawTagReference() = setup(object {
    }) exercise {
        mergeOver(schemaOnly("$RAW/3.11.0/schemas/digger.schema.json")).schema()
    } verify { schema ->
        schema.assertIsEqualTo("$RAW/3.12.0/schemas/digger.schema.json")
    }

    @Test
    fun mergeKeepsUnpinnedReferencesUnpinned() = setup(object {
        val unpinned = listOf(
            "$RELEASES/latest/download/digger.schema.json",
            "$RAW/main/schemas/digger.schema.json",
        )
    }) exercise {
        unpinned.map { mergeOver(schemaOnly(it)).schema() }
    } verify { schemas ->
        schemas.assertIsEqualTo(unpinned)
    }

    @Test
    fun mergeWithDevelopmentVersionKeepsExistingPin() = setup(object {
        val pinned = "$RELEASES/download/3.11.0/digger.schema.json"
    }) exercise {
        generate(existing = Json.encodeToString(schemaOnly(pinned)), merge = true, version = "3.12.0-SNAPSHOT").schema()
    } verify { schema ->
        schema.assertIsEqualTo(pinned)
    }

    @Test
    fun mergeSwapsSchemaNameAndKeepsSelfHostedOrRelativeBase() = setup(object {
        val references = listOf("https://example.com/schemas/digger.schema.json", "digger.schema.json")
    }) exercise {
        references.map { mergeOver(schemaOnly(it), fileName = ".zgt").schema() }
    } verify { schemas ->
        schemas.assertIsEqualTo(listOf("https://example.com/schemas/$SHARED_SCHEMA_FILE_NAME", SHARED_SCHEMA_FILE_NAME))
    }

    @Test
    fun mergeLeavesUnrecognizedSchemaReferenceUnchanged() = setup(object {
        val reference = "https://example.com/my-settings-schema.json"
    }) exercise {
        mergeOver(schemaOnly(reference), fileName = ".zgt").schema()
    } verify { schema ->
        schema.assertIsEqualTo(reference)
    }

    @Test
    fun mergeIntoCustomFileWithOtherToolsSettingsAndNoReferenceAddsSharedSchema() = setup(object {
    }) exercise {
        mergeOver(JsonObject(mapOf("releaseBranch" to JsonPrimitive("main"))), fileName = "settings.json").schema()
    } verify { schema ->
        schema.assertIsEqualTo("$RELEASES/download/3.12.0/$SHARED_SCHEMA_FILE_NAME")
    }

    @Test
    fun mergeReplacesNullSchemaReferenceAndKeepsNonStringOne() = setup(object {
        val nonString = JsonObject(mapOf("\$schema" to JsonPrimitive(42)))
    }) exercise {
        listOf(
            mergeOver(JsonObject(mapOf("\$schema" to JsonNull)))["\$schema"],
            mergeOver(nonString)["\$schema"],
        )
    } verify { references ->
        references.assertIsEqualTo(listOf(JsonPrimitive("$RELEASES/download/3.12.0/digger.schema.json"), JsonPrimitive(42)))
    }

    @Test
    fun mergeOnlyBumpsDocumentedPinnedForms() = setup(object {
        val undocumented = "$RAW/3.11.0/other/digger.schema.json"
    }) exercise {
        mergeOver(schemaOnly(undocumented)).schema()
    } verify { schema ->
        schema.assertIsEqualTo(undocumented)
    }

    @Test
    fun generatedFileResolvesNameInDirectoryAndPrettyPrints() = setup(object {
        val read = mutableListOf<String>()
    }) exercise {
        ConventionTool.DIGGER.generateSettingsFile(
            file = "",
            directory = "/repo",
            defaults = defaults,
            merge = false,
            version = "3.12.0",
        ) { path -> read.add(path).let { null } }
    } verify { generated ->
        read.assertIsEqualTo(listOf("/repo/.digger"))
        (generated.fileName to generated.path).assertIsEqualTo(".digger" to "/repo/.digger")
        Json.parseToJsonElement(generated.contents).assertIsEqualTo(
            JsonObject(mapOf("\$schema" to JsonPrimitive("$RELEASES/download/3.12.0/digger.schema.json")) + defaults),
        )
        generated.contents.lines().take(2)
            .assertIsEqualTo(listOf("{", "    \"\$schema\": \"$RELEASES/download/3.12.0/digger.schema.json\","))
    }

    @Test
    fun existingFileWithoutMergeIsRefused() = setup(object {
    }) exercise {
        runCatching { generate(existing = "{}") }
    } verify { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("File already exists.")
    }

    @Test
    fun emptyExistingFileIsTreatedAsAbsent() = setup(object {
    }) exercise {
        generate(existing = "")
    } verify { result ->
        result.assertIsEqualTo(
            JsonObject(mapOf("\$schema" to JsonPrimitive("$RELEASES/download/3.12.0/digger.schema.json")) + defaults),
        )
    }

    @Test
    fun malformedExistingFileIsReportedByName() = setup(object {
    }) exercise {
        runCatching { generate(existing = """{"label": "x", invalid}""", merge = true) }.exceptionOrNull()
    } verify { failure ->
        (failure is SettingsFileException && failure.message?.startsWith("Failed to parse .digger file: ") == true)
            .assertIsEqualTo(true, "$failure")
    }

    @Test
    fun nonObjectExistingFileIsReportedByName() = setup(object {
    }) exercise {
        runCatching { generate(existing = "[]", merge = true) }.exceptionOrNull()?.message
    } verify { message ->
        message.assertIsEqualTo("Failed to parse .digger file: expected a JSON object.")
    }

    @Test
    fun otherToolsOwnFileIsRefused() = setup(object {
    }) exercise {
        listOf(
            runCatching { generate(fileName = "sub/.tagger") },
            runCatching { generate(fileName = ".digger", tool = ConventionTool.TAGGER) },
        ).map { it.exceptionOrNull()?.message }
    } verify { messages ->
        messages.assertIsEqualTo(
            listOf(
                ".tagger holds Tagger settings; write Digger settings to .digger or a shared file (.ze-great-tools, .zegreattools, or .zgt).",
                ".digger holds Digger settings; write Tagger settings to .tagger or a shared file (.ze-great-tools, .zegreattools, or .zgt).",
            ),
        )
    }
}
