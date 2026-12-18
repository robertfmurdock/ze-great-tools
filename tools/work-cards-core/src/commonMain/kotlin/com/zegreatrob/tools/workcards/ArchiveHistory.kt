@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.adapter.git.runProcess

internal fun WorkCardLayout.archiveTimes(archived: List<ListedWorkCard>): Map<String, Long?> {
    if (archived.isEmpty()) return emptyMap()
    return runCatching {
        if (git("rev-parse", "--is-shallow-repository").trim() != "false") return emptyMap()
        val history = git(
            "log", "--relative", "--first-parent", "--diff-merges=first-parent", "--no-renames", "--diff-filter=AD",
            "--format=%ct", "--name-status", "-z", "HEAD", "--", archivedDirectory,
        )
        history.latestEntries(archived.map { it.path }.toSet())
    }.getOrDefault(emptyMap())
}

internal fun WorkCardLayout.git(vararg args: String) = runProcess(
    listOf("git", "--no-lazy-fetch", "--literal-pathspecs") + args,
    workspace.absoluteNormalized().absolutePathString,
)

// NUL-delimited timestamps alternate with groups of status/path pairs, newest commit first.
private fun String.latestEntries(paths: Set<String>): Map<String, Long?> = buildMap {
    val tokens = splitToSequence('\u0000').iterator()
    var timestamp: Long? = null
    while (tokens.hasNext() && size < paths.size) {
        val token = tokens.next().trimStart()
        when (token) {
            "A", "D" -> {
                val path = tokens.next()
                if (path in paths && path !in this) put(path, timestamp.takeIf { token == "A" })
            }

            "" -> Unit

            else -> timestamp = token.toLong()
        }
    }
}
