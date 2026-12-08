package com.zegreatrob.tools.conventions.schema

import com.networknt.schema.InputFormat
import com.networknt.schema.JsonSchemaFactory
import com.networknt.schema.SchemaLocation
import com.networknt.schema.SpecVersion
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.tagger.json.TaggerConfig
import com.zegreatrob.tools.tagger.json.runtimeDefaultConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

class ConventionSchemasTest {

    @Test
    fun taggerSchemaAcceptsGeneratedSettingsFileWithSchemaReference() = setup(object {
        val generatedSettings = settingsFileJson
            .encodeToJsonElement(TaggerConfig.serializer(), runtimeDefaultConfig)
            .jsonObject
        val file = JsonObject(generatedSettings + ("\$schema" to JsonPrimitive("https://example.com/tagger.schema.json")))
    }) exercise {
        validate("tagger.schema.json", file)
    } verify { errors ->
        errors.assertIsEqualTo(emptyList())
    }

    @Test
    fun taggerSchemaRejectsUnknownKey() = setup(object {
        val file = """{"releaseBranch": "main", "relaseBranch": "main"}"""
    }) exercise {
        validate("tagger.schema.json", file)
    } verify { errors ->
        errors.assertIsEqualTo(listOf("$: property 'relaseBranch' is not evaluated and the schema does not allow unevaluated properties"))
    }

    @Test
    fun taggerSchemaRejectsWrongType() = setup(object {
        val file = """{"implicitPatch": "yes"}"""
    }) exercise {
        validate("tagger.schema.json", file)
    } verify { errors ->
        errors.assertIsEqualTo(listOf("$.implicitPatch: string found, [boolean, null] expected"))
    }

    @Test
    fun taggerSchemaRejectsVersionRegexMissingNamedGroup() = setup(object {
        val file = """{"versionRegex": "(?<major>M)|(?<minor>m)|(?<patch>p)"}"""
    }) exercise {
        validate("tagger.schema.json", file)
    } verify { errors ->
        errors.map { it.substringBefore(" the regex pattern") }
            .assertIsEqualTo(listOf("$.versionRegex: does not match"))
    }

    @Test
    fun taggerSchemaAcceptsVersionRegexWithEveryNamedGroup() = setup(object {
        val file = """{"versionRegex": "(?<major>M)|(?<minor>m)|(?<patch>p)|(?<none>n)"}"""
    }) exercise {
        validate("tagger.schema.json", file)
    } verify { errors ->
        errors.assertIsEqualTo(emptyList())
    }

    @Test
    fun diggerSchemaRejectsStoryIdRegexWithoutNamedGroup() = setup(object {
        val file = """{"storyIdRegex": "\\[(.*?)\\]", "easeRegex": "-(?<ease>[1-5])-"}"""
    }) exercise {
        validate("digger.schema.json", file)
    } verify { errors ->
        errors.map { it.substringBefore(" the regex pattern") }
            .assertIsEqualTo(listOf("$.storyIdRegex: does not match"))
    }

    @Test
    fun diggerSchemaRejectsTaggerOnlyKey() = setup(object {
        val file = """{"label": "app", "implicitPatch": true}"""
    }) exercise {
        validate("digger.schema.json", file)
    } verify { errors ->
        errors.assertIsEqualTo(listOf("$: property 'implicitPatch' is not evaluated and the schema does not allow unevaluated properties"))
    }

    @Test
    fun sharedSchemaAcceptsSettingsOfBothTools() = setup(object {
        val file = """{"releaseBranch": "main", "implicitPatch": false, "minorRegex": "feat:", "storyIdRegex": "(?<storyId>[A-Z]+-\\d+)", "label": "app"}"""
    }) exercise {
        validate("ze-great-tools.schema.json", file)
    } verify { errors ->
        errors.assertIsEqualTo(emptyList())
    }

    @Test
    fun sharedSchemaRejectsUnknownKey() = setup(object {
        val file = """{"minorRegex": "feat:", "storyRegex": "(?<storyId>.*)"}"""
    }) exercise {
        validate("ze-great-tools.schema.json", file)
    } verify { errors ->
        errors.assertIsEqualTo(listOf("$: property 'storyRegex' is not evaluated and the schema does not allow unevaluated properties"))
    }

    @Test
    fun sharedSchemaReportsOnlyTheInvalidSetting() = setup(object {
        val file = """{"releaseBranch": "main", "minorRegex": "feat:", "label": "app", "easeRegex": "-([1-5])-"}"""
    }) exercise {
        validate("ze-great-tools.schema.json", file)
    } verify { errors ->
        errors.map { it.substringBefore(" the regex pattern") }
            .assertIsEqualTo(listOf("$.easeRegex: does not match"))
    }

    @Test
    fun schemaDefaultsComeFromRuntimeDefaults() = setup(object {
        val tagger = schema("tagger.schema.json")
        val digger = schema("digger.schema.json")
    }) exercise {
        mapOf(
            "majorRegex" to tagger,
            "implicitPatch" to tagger,
            "storyIdRegex" to digger,
            "releaseBranch" to tagger,
        ).mapValues { (name, schema) -> schema.setting(name)["default"]?.jsonPrimitive?.content }
    } verify { defaults ->
        defaults.assertIsEqualTo(
            mapOf(
                "majorRegex" to runtimeDefaultConfig.majorRegex,
                "implicitPatch" to runtimeDefaultConfig.implicitPatch.toString(),
                "storyIdRegex" to MessageDigger.Defaults.storyIdRegex.pattern,
                "releaseBranch" to null,
            ),
        )
    }
}

private val settingsFileJson = Json { encodeDefaults = true }

private fun schema(fileName: String) = conventionSchemas().getValue(fileName)

private fun JsonObject.setting(name: String) = getValue("\$defs").jsonObject
    .getValue("settings").jsonObject
    .getValue("properties").jsonObject
    .getValue(name).jsonObject

private const val SCHEMA_BASE = "https://schemas.example.test/"

private val schemaFactory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V201909) { builder ->
    builder.schemaLoaders { loaders ->
        loaders.schemas(conventionSchemas().map { (name, schema) -> SCHEMA_BASE + name to schema.toString() }.toMap())
    }
}

private fun validate(schemaFileName: String, file: JsonObject): List<String> = validate(schemaFileName, file.toString())

private fun validate(schemaFileName: String, file: String): List<String> = schemaFactory
    .getSchema(SchemaLocation.of(SCHEMA_BASE + schemaFileName))
    .validate(file, InputFormat.JSON)
    .map { it.message }
