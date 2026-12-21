package com.zegreatrob.tools.digger

import com.zegreatrob.tools.adapter.git.GitAdapter
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class GitWriteClock(private val projectDir: String, private var time: Instant) {
    fun next(): GitAdapter {
        time += 1.seconds
        val date = time.toString()
        return GitAdapter(projectDir, env = mapOf("GIT_AUTHOR_DATE" to date, "GIT_COMMITTER_DATE" to date))
    }
}
