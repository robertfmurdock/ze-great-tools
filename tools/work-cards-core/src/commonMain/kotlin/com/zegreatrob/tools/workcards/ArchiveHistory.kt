package com.zegreatrob.tools.workcards

internal fun WorkCardLayout.archiveTimes(archived: List<ListedWorkCard>): Map<String, Long?> = runCatching {
    val history = git(
        "log", "--relative", "--first-parent", "--diff-merges=first-parent", "--no-renames", "--diff-filter=AD",
        "--format=%ct", "--name-status", "-z", "HEAD", "--", archivedDirectory,
    )
    history.latestEntries(archived.map { it.path }.toSet())
}.getOrDefault(emptyMap())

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
