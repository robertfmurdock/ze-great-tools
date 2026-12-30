package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.adapter.git.runProcess

internal fun WorkCardLayout.git(vararg args: String) = runProcess(
    listOf("git", "--no-lazy-fetch", "--literal-pathspecs") + args,
    workspace.absoluteNormalized().absolutePathString,
)

internal enum class HistoryEvent(override val label: String) : CardDate {
    CREATED("created"),
    ENTERED("entered"),
}

internal fun WorkCardLayout.historyTimes(cards: List<ListedWorkCard>, event: HistoryEvent): Map<String, Long?> {
    val directories = mapOf(
        workspace.resolve(activeDirectory).relativePathFrom(workspace) to WorkCardStatus.ACTIVE,
        workspace.resolve(archivedDirectory).relativePathFrom(workspace) to WorkCardStatus.ARCHIVED,
    )
    val histories = cards.associate { it.id to CardHistory() }
    val counts = directories.keys.flatMap { workspace.resolve(it).listFiles().orEmpty().toList() }
        .mapNotNull { it.cardFileName()?.id }.groupingBy { it }.eachCount()
    return runCatching {
        val log = git(
            "log", "--reverse", "--relative", "--first-parent", "--diff-merges=first-parent", "--no-renames", "--diff-filter=AD",
            "--format=%ct", "--name-status", "-z", "HEAD", "--", activeDirectory, archivedDirectory,
        )
        log.replay(directories, histories)
        cards.associate { card ->
            card.path to histories[card.id]?.time(card.status, event)?.takeIf { counts[card.id] == 1 }
        }
    }.getOrDefault(emptyMap())
}

private class CardHistory {
    private val paths = mutableMapOf<String, WorkCardStatus>()
    private var created: Long? = null
    private var ambiguous = false

    private var current: WorkCardStatus? = null
    private var entered: Long? = null

    fun change(path: String, status: WorkCardStatus?) {
        if (status == null) paths.remove(path) else paths[path] = status
    }

    fun finishCommit(time: Long) {
        if (paths.size > 1) ambiguous = true
        val next = paths.values.singleOrNull()
        if (created == null && next != null) created = time
        if (next != current) entered = time
        current = next
    }

    fun time(status: WorkCardStatus, event: HistoryEvent): Long? {
        if (ambiguous) return null
        return when (event) {
            HistoryEvent.CREATED -> created
            HistoryEvent.ENTERED -> entered.takeIf { current == status }
        }
    }
}

private fun String.replay(directories: Map<String, WorkCardStatus>, histories: Map<String, CardHistory>) {
    val tokens = splitToSequence('\u0000').iterator()
    val changed = mutableSetOf<CardHistory>()
    var time = 0L
    while (tokens.hasNext()) {
        when (val token = tokens.next().trimStart()) {
            "A", "D" -> {
                val path = tokens.next()
                val status = directories[path.substringBeforeLast('/', "")] ?: continue
                val id = parseCardName(path.substringAfterLast('/'))?.id ?: continue
                val history = histories[id] ?: continue
                history.change(path, status.takeIf { token == "A" })
                changed.add(history)
            }

            "" -> Unit

            else -> {
                changed.forEach { it.finishCommit(time) }
                changed.clear()
                time = token.toLong()
            }
        }
    }
    changed.forEach { it.finishCommit(time) }
}
