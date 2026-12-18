@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.conventions.schema

import com.networknt.schema.InputFormat
import com.networknt.schema.SchemaLocation
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SchemaRegistryConfig
import com.networknt.schema.SpecificationVersion
import com.networknt.schema.path.PathType
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.conventions.ConventionTool
import com.zegreatrob.tools.conventions.settingsFile
import com.zegreatrob.tools.digger.core.MessageDigger
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.diggerDefaultConfig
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
    fun generatedSettingsFilesValidateAgainstTheSchemaTheyReference() = setup(object {
        val tagger = settingsFileJson.encodeToJsonElement(TaggerConfig.serializer(), runtimeDefaultConfig).jsonObject
        val digger = settingsFileJson.encodeToJsonElement(DiggerConfig.serializer(), diggerDefaultConfig).jsonObject
        fun ConventionTool.generate(fileName: String, defaults: JsonObject, existing: JsonObject? = null) = settingsFile(fileName, defaults, existing?.toString(), merge = existing != null, version = "3.12.0")
        val taggerThenDigger = ConventionTool.DIGGER.generate(".zgt", digger, ConventionTool.TAGGER.generate(".zgt", tagger))
        val diggerThenTagger = ConventionTool.TAGGER.generate(".zgt", tagger, ConventionTool.DIGGER.generate(".zgt", digger))
        val files = mapOf(
            ".tagger" to ConventionTool.TAGGER.generate(".tagger", tagger),
            ".digger" to ConventionTool.DIGGER.generate(".digger", digger),
            ".zgt tagger then digger" to taggerThenDigger,
            ".zgt digger then tagger" to diggerThenTagger,
            "settings.json digger over tagger" to ConventionTool.DIGGER.generate("settings.json", digger, ConventionTool.TAGGER.generate("settings.json", tagger)),
        )
    }) exercise {
        files.mapValues { (_, file) ->
            val schemaFileName = file.getValue("\$schema").jsonPrimitive.content.substringAfterLast('/')
            schemaFileName to validate(schemaFileName, file)
        }
    } verify { results ->
        results.assertIsEqualTo(
            mapOf(
                ".tagger" to ("tagger.schema.json" to emptyList()),
                ".digger" to ("digger.schema.json" to emptyList()),
                ".zgt tagger then digger" to ("ze-great-tools.schema.json" to emptyList()),
                ".zgt digger then tagger" to ("ze-great-tools.schema.json" to emptyList()),
                "settings.json digger over tagger" to ("ze-great-tools.schema.json" to emptyList<String>()),
            ),
        )
        taggerThenDigger.assertIsEqualTo(diggerThenTagger, "Both chain orders should hold the same settings")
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

private val schemaRegistry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2019_09) { builder ->
    builder.schemaRegistryConfig(SchemaRegistryConfig.builder().pathType(PathType.JSON_PATH).build())
    builder.schemas(conventionSchemas().entries.associate { (name, schema) -> SCHEMA_BASE + name to schema.toString() })
}

private fun validate(schemaFileName: String, file: JsonObject): List<String> = validate(schemaFileName, file.toString())

private fun validate(schemaFileName: String, file: String): List<String> = schemaRegistry
    .getSchema(SchemaLocation.of(SCHEMA_BASE + schemaFileName))
    .validate(file, InputFormat.JSON)
    .map { "${it.instanceLocation}: ${it.message}" }
