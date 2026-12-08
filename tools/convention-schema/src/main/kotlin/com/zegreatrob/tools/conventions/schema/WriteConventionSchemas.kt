package com.zegreatrob.tools.conventions.schema

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.File

private val schemaJson = Json {
    prettyPrint = true
    prettyPrintIndent = "  "
}

fun main(args: Array<String>) {
    val outputDirectory = File(args.single()).apply { mkdirs() }
    conventionSchemas().forEach { (fileName, schema) ->
        outputDirectory.resolve(fileName).writeText(schemaJson.encodeToString(JsonObject.serializer(), schema) + "\n")
    }
}
