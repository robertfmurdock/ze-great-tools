package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.zegreatrob.minassert.assertIsEqualTo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal fun CliktCommandTestResult.assertShallowWarningAndReadJsonData(): JsonElement? {
    statusCode.assertIsEqualTo(0, stderr)
    stderr.trim().lines().singleOrNull()
        ?.contains("This checkout is shallow")
        .assertIsEqualTo(true, stderr)
    val response = Json.parseToJsonElement(stdout).jsonObject
    response["status"]
        ?.jsonPrimitive
        ?.content
        .assertIsEqualTo("success")
    return response["data"]
}
