package com.zegreatrob.tools.checks

import org.gradle.api.logging.Logging
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

internal class Reporter(client: ChecksClient, updateIntervalMillis: Long) {
    val activity = Activity()
    private val logger = Logging.getLogger(Reporter::class.java)
    private val worker = Executors.newSingleThreadScheduledExecutor { Thread(it, "GitHub Checks").apply { isDaemon = true } }
    private val run = CheckRun(client, activity, logger::warn)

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
                logger.warn("GitHub Checks timed out waiting for the final result.")
                worker.shutdownNow()
            }
        } catch (_: InterruptedException) {
            worker.shutdownNow()
            Thread.currentThread().interrupt()
        }
    }
}
