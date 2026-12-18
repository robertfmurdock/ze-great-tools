package com.zegreatrob.tools.tagger.json

import com.zegreatrob.tools.InternalToolsApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

private const val SCHEMA_REFERENCE_KEY = "\$schema"

/** Decodes a `.tagger` file strictly: unknown keys are errors, except an editor's top-level `$schema` reference. */
@InternalToolsApi
fun decodeTaggerFile(contents: String): TaggerConfig {
    val element = Json.parseToJsonElement(contents)
    val settings = (element as? JsonObject)?.let { JsonObject(it - SCHEMA_REFERENCE_KEY) } ?: element
    return Json.decodeFromJsonElement(TaggerConfig.serializer(), settings)
}
