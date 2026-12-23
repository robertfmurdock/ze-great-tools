package com.zegreatrob.tools.checks

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

internal class Reporter(client: ChecksClient, updateIntervalMillis: Long, reportError: (String) -> Unit) {
    val activity = Activity()
    private val worker = Executors.newSingleThreadScheduledExecutor { Thread(it, "GitHub Checks").apply { isDaemon = true } }
    private val run = CheckRun(client, activity, reportError)

    init {
        worker.execute { run.create() }
    }

    private val interval = updateIntervalMillis.coerceAtLeast(50L)
    private val updates = worker.scheduleWithFixedDelay({ run.update() }, interval, interval, TimeUnit.MILLISECONDS)

    fun close() {
        worker.shutdownNow()
    }

    fun finish(conclusion: String) {
        updates.cancel(false)
        worker.execute { run.update(conclusion) }
        worker.shutdown()
        try {
            if (!worker.awaitTermination(3, TimeUnit.SECONDS)) {
                run.reportFinalTimeout()
                worker.shutdownNow()
            }
        } catch (_: InterruptedException) {
            worker.shutdownNow()
            Thread.currentThread().interrupt()
        }
    }
}
