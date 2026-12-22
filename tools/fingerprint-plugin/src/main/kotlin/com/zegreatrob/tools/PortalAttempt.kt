package com.zegreatrob.tools

import java.io.File
import java.util.UUID

internal class PortalAttempt(private val directory: File, private val identity: String) {
    private val intent = directory.resolve("intent")
    private val visible = directory.resolve("visible")
    private val accepted = directory.resolve("accepted")
    private val rejection = directory.resolve("rejected-unpublished")

    fun observed(path: String) {
        if (!visible.exists()) visible.save(path)
    }

    fun begin(firstVisible: () -> String?): Boolean {
        directory.mkdirs()
        if (visible.exists() || accepted.exists()) return false
        val retry = intent.exists()
        if (retry) {
            check(intent.readText().startsWith("$identity\n")) { "Changed Portal attempt at $directory" }
            if (!rejection.isFile || rejection.readText() != intent.readText()) return false
        }
        firstVisible()?.let {
            observed(it)
            return false
        }
        val claim = directory.resolve(if (retry) "retry" else "start")
        check(claim.createNewFile()) { "Inspect Portal $identity at $directory before resuming" }
        intent.save("$identity\n${UUID.randomUUID()}")
        return true
    }

    fun accepted() = accepted.save(intent.readText())
}
