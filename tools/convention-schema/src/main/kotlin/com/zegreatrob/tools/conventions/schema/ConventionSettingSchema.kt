package com.zegreatrob.tools.conventions.schema

import com.zegreatrob.tools.conventions.ConventionSetting
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

internal data class Setting(val name: String, val kind: SerialKind, val annotation: ConventionSetting)

@OptIn(ExperimentalSerializationApi::class)
internal fun SerialDescriptor.settings(): List<Setting> = (0 until elementsCount).map { index ->
    val name = getElementName(index)
    Setting(
        name = name,
        kind = getElementDescriptor(index).kind,
        annotation = getElementAnnotations(index).filterIsInstance<ConventionSetting>().singleOrNull()
            ?: error("$serialName.$name needs a @ConventionSetting description to appear in the schema."),
    )
}

internal fun Setting.schema(default: JsonElement?): JsonObject = buildJsonObject {
    put("description", annotation.description)
    putJsonArray("type") {
        add(jsonType())
        add("null")
    }
    default?.let { put("default", it) }
    annotation.requiredGroups.takeIf { it.isNotEmpty() }
        ?.let { groups -> put("pattern", groups.joinToString("", prefix = "^") { "(?=[\\s\\S]*\\?<$it>)" }) }
}

private fun Setting.jsonType(): String = when (kind) {
    PrimitiveKind.STRING -> "string"
    PrimitiveKind.BOOLEAN -> "boolean"
    else -> error("Setting '$name' has kind $kind, which the convention schema does not support.")
}
