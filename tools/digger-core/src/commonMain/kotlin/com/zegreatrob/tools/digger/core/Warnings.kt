package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
class WarningsEscalated(val warnings: List<String>) : RuntimeException("Warnings escalated to errors: ${warnings.joinToString("; ")}")

/** Emits each warning as it is raised. When [warningsAsErrors] is on, fails after the report if any were raised. */
@InternalToolsApi
fun <T> reportWarnings(warningsAsErrors: Boolean, emit: (String) -> Unit, report: (warn: (String) -> Unit) -> T): T {
    val raised = mutableListOf<String>()
    val result = report { warning ->
        raised += warning
        emit(warning)
    }
    if (warningsAsErrors && raised.isNotEmpty()) throw WarningsEscalated(raised.toList())
    return result
}
