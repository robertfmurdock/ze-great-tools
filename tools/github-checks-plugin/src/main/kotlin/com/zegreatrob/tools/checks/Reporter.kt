package com.zegreatrob.tools.checks

import org.gradle.api.logging.Logging
import java.net.http.HttpTimeoutException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

internal class Reporter(private val client: ChecksClient) {
    val activity = Activity()
    private val logger = Logging.getLogger(Reporter::class.java)
    private val worker = Executors.newSingleThreadScheduledExecutor { Thread(it, "GitHub Checks").apply { isDaemon = true } }
    private var id: Long? = null

    init {
        worker.execute { report { id = client.create() } }
    }

    private val updates = worker.scheduleWithFixedDelay({ update(null) }, 10, 10, TimeUnit.SECONDS)

    private fun update(conclusion: String?) {
        id?.let { report { client.update(it, activity.summary(final = conclusion != null), conclusion) } }
    }

    private fun report(send: () -> Unit) {
        try {
            send()
        } catch (e: CheckRejected) {
            val advice = when (e.status) {
                403, 429 -> "Check checks:write and rate limits before retrying."
                else -> "Check credentials, repository and SHA."
            }
            val run = id?.let { ", check run $it" }.orEmpty()
            logger.warn("GitHub Checks stopped (HTTP ${e.status})$run. $advice")
            id = null
        } catch (_: HttpTimeoutException) {
            logger.warn("GitHub Checks request timed out. Check endpoint and connectivity.")
        } catch (e: Exception) {
            logger.warn("GitHub Checks request failed. Check endpoint and connectivity (${e.javaClass.simpleName}).")
        }
    }

    fun close() {
        worker.shutdownNow()
    }

    fun finish(conclusion: String) {
        updates.cancel(false)
        worker.execute { update(conclusion) }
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
