package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
enum class RepositoryDepth { SHALLOW, FULL, INDETERMINATE }

@InternalToolsApi
fun repositoryDepth(workingDirectory: String): RepositoryDepth = repositoryDepth { args ->
    runProcess(listOf("git", "--no-lazy-fetch", "--literal-pathspecs") + args, workingDirectory)
}

internal fun repositoryDepth(git: (List<String>) -> String): RepositoryDepth {
    val result = runCatching { git(listOf("rev-parse", "--is-shallow-repository")).trim() }
    return when (result.getOrNull()) {
        "true" -> RepositoryDepth.SHALLOW
        "false" -> RepositoryDepth.FULL
        else -> RepositoryDepth.INDETERMINATE
    }
}
