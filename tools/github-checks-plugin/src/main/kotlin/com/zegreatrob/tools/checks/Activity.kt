package com.zegreatrob.tools.checks

import org.gradle.tooling.events.task.TaskFailureResult
import org.gradle.tooling.events.task.TaskFinishEvent
import org.gradle.tooling.events.task.TaskSkippedResult
import org.gradle.tooling.events.task.TaskSuccessResult

internal class Activity {
    private val unsafeCharacter = Regex("[^a-zA-Z0-9._:-]")
    private val started = System.nanoTime()
    private val recent = ArrayDeque<String>()
    private var count = 0

    @Synchronized
    fun record(event: TaskFinishEvent) {
        count++
        if (recent.size == 10) recent.removeFirst()
        val path = event.descriptor.taskPath.take(240).replace(unsafeCharacter, "_")
        recent.addLast("$path — ${event.outcome()}")
    }

    @Synchronized
    fun summary(): String {
        val seconds = (System.nanoTime() - started) / 1_000_000_000
        val noun = if (count == 1) "task" else "tasks"
        return "$count $noun finished · ${seconds}s since reporting started\n\n" +
            recent.joinToString("\n") { "- `$it`" }
    }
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
