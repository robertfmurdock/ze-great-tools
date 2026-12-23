package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.zegreatrob.minassert.assertIsEqualTo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal fun CliktCommandTestResult.assertShallowWarningAndReadJsonData(): JsonElement? {
    statusCode.assertIsEqualTo(0, stderr)
    stderr.lines().count { "This checkout is shallow" in it }
        .assertIsEqualTo(1, stderr)
    val response = Json.parseToJsonElement(stdout).jsonObject
    response["status"]
        ?.jsonPrimitive
        ?.content
        .assertIsEqualTo("success")
    return response["data"]
}
