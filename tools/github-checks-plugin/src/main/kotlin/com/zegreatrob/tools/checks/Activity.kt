package com.zegreatrob.tools.checks

import org.gradle.tooling.events.task.TaskFailureResult
import org.gradle.tooling.events.task.TaskFinishEvent
import org.gradle.tooling.events.task.TaskSkippedResult
import org.gradle.tooling.events.task.TaskSuccessResult

private const val MAX_VISIBLE = 40

internal class Activity {
    private val unsafeCharacter = Regex("[^a-zA-Z0-9._:-]")
    private val reportingStarted = System.nanoTime()
    private val active = linkedMapOf<String, Long>()
    private val recent = ArrayDeque<String>()
    private var count = 0

    @Synchronized
    fun started(path: String) {
        active[path] = System.nanoTime()
    }

    @Synchronized
    fun record(event: TaskFinishEvent) {
        active.remove(event.descriptor.taskPath)
        count++
        if (recent.size == 10) recent.removeFirst()
        val path = event.descriptor.taskPath.displayPath()
        recent.addLast("$path — ${event.outcome()}")
    }

    @Synchronized
    fun summary(final: Boolean): String {
        val now = System.nanoTime()
        val seconds = (now - reportingStarted) / 1_000_000_000
        val noun = if (count == 1) "task" else "tasks"
        val running = if (final || active.isEmpty()) "" else runningTasks(now)
        return running + "$count $noun finished · ${seconds}s since reporting started\n\n" +
            recent.joinToString("\n") { "- `$it`" }
    }

    private fun runningTasks(now: Long): String {
        val tasks = active.entries.take(MAX_VISIBLE).joinToString("\n") { (path, since) ->
            "- `${path.displayPath()}` — ${(now - since) / 1_000_000_000}s"
        }
        val more = if (active.size > MAX_VISIBLE) "\n+ ${active.size - MAX_VISIBLE} more" else ""
        return "### Running now\n$tasks$more\n\n"
    }

    private fun String.displayPath() = take(240).replace(unsafeCharacter, "_")
}

private fun TaskFinishEvent.outcome() = when (val outcome = result) {
    is TaskFailureResult -> "failed"

    is TaskSkippedResult -> "skipped"

    is TaskSuccessResult -> when {
        outcome.isFromCache -> "from cache"
        outcome.isUpToDate -> "up-to-date"
        else -> "executed"
    }

    else -> "finished"
}
