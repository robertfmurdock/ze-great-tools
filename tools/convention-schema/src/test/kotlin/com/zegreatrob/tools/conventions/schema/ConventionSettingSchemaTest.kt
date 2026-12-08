package com.zegreatrob.tools.conventions.schema

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.conventions.ConventionSetting
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test

class ConventionSettingSchemaTest {

    @Test
    fun settingWithoutDescriptionFailsGeneration() = setup(object {
        val descriptor = Undocumented.serializer().descriptor
    }) exercise {
        runCatching { descriptor.settings() }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("com.zegreatrob.tools.conventions.schema.Undocumented.label needs a @ConventionSetting description to appear in the schema.")
    }

    @Test
    fun sharedSettingDescribedDifferentlyByEachToolFailsGeneration() = setup(object {
        val first = mapOf("minorRegex" to JsonObject(mapOf("description" to JsonPrimitive("one"))))
        val second = mapOf("minorRegex" to JsonObject(mapOf("description" to JsonPrimitive("two"))))
    }) exercise {
        runCatching { first.requireAgreementWith(second) }
    } verify { result ->
        result.exceptionOrNull()?.message
            ?.substringBefore(":")
            .assertIsEqualTo("Setting 'minorRegex' is described differently by each tool")
    }
}

@Serializable
private data class Undocumented(
    @ConventionSetting("Documented.")
    val name: String? = null,
    val label: String? = null,
)
