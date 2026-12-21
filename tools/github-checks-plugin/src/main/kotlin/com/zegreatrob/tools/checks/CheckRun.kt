package com.zegreatrob.tools.checks

import java.net.http.HttpTimeoutException

internal class CheckRun(
    private val client: ChecksClient,
    private val activity: Activity,
    private val warn: (String) -> Unit,
) {
    private var id: Long? = null

    fun create() = report { id = client.create() }

    fun update(conclusion: String? = null) {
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
            warn("GitHub Checks stopped (HTTP ${e.status})$run. $advice")
            id = null
        } catch (_: HttpTimeoutException) {
            warn("GitHub Checks request timed out. Check endpoint and connectivity.")
        } catch (e: Exception) {
            warn("GitHub Checks request failed. Check endpoint and connectivity (${e.javaClass.simpleName}).")
        }
    }
}
