package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
enum class RepositoryDepth { SHALLOW, FULL, INDETERMINATE }

@InternalToolsApi
fun repositoryDepth(workingDirectory: String): RepositoryDepth {
    val command = listOf("git", "--no-lazy-fetch", "--literal-pathspecs", "rev-parse", "--is-shallow-repository")
    return when (runCatching { runProcess(command, workingDirectory).trim() }.getOrNull()) {
        "true" -> RepositoryDepth.SHALLOW
        "false" -> RepositoryDepth.FULL
        else -> RepositoryDepth.INDETERMINATE
    }
}
