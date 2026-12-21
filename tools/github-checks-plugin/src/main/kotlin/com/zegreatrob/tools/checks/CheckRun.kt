package com.zegreatrob.tools.checks

import java.net.http.HttpTimeoutException

internal class CheckRun(
    private val client: CheckRequests,
    private val activity: Activity,
    private val warn: (String) -> Unit,
) {
    // If the final wait times out, the finishing thread needs the ID while the worker may still be running.
    @Volatile private var id: Long? = null
    private var stopped = false

    fun create() = report { id = client.create() }

    fun update(conclusion: String? = null) {
        if (stopped) return
        id?.let { report { client.update(it, activity.summary(final = conclusion != null), conclusion) } }
    }

    fun warnFinalTimeout() {
        warn("GitHub Checks timed out waiting for the final result${runLabel()}.")
    }

    private fun runLabel() = id?.let { ", check run $it" }.orEmpty()

    private fun report(send: () -> Unit) {
        try {
            send()
        } catch (e: CheckRejected) {
            val advice = when (e.status) {
                403, 429 -> "Check checks:write and rate limits before retrying."
                else -> "Check credentials, repository and SHA."
            }
            warn("GitHub Checks stopped (HTTP ${e.status})${runLabel()}. $advice")
            stopped = true
        } catch (_: HttpTimeoutException) {
            warn("GitHub Checks request timed out${runLabel()}. Check endpoint and connectivity.")
        } catch (e: Exception) {
            warn("GitHub Checks request failed. Check endpoint and connectivity (${e.javaClass.simpleName}).")
        }
    }
}
