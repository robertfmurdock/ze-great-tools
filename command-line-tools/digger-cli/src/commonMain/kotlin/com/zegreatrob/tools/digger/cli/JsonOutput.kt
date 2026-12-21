package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.ProgramResult
import com.zegreatrob.tools.digger.core.TagVerificationFailure
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
data class SuccessResponse(
    val status: String,
    val data: JsonElement,
)

@Serializable
data class ErrorResponse(
    val status: String,
    val error: String,
    val code: String,
)

fun successResponse(data: JsonElement): String = Json.encodeToString(SuccessResponse.serializer(), SuccessResponse(status = "success", data = data))

fun errorResponse(message: String, code: String): String = Json.encodeToString(ErrorResponse.serializer(), ErrorResponse(status = "error", error = message, code = code))

internal fun CliktCommand.report(format: OutputFormat, produce: () -> String): String = try {
    produce()
} catch (failure: TagVerificationFailure) {
    if (format == OutputFormat.TEXT) throw CliktError(failure.message)
    echo(errorResponse(failure.message, failure.code))
    throw ProgramResult(1)
}
