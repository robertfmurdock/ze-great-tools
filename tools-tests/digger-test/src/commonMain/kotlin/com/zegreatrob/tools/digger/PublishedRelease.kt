package com.zegreatrob.tools.digger

import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.writeToFile

internal fun publishReleasesAndRemoveLocalV1(origin: String, projectDir: String) {
    runProcess(listOf("git", "init", "--bare"), origin)
    val git = GitAdapter(projectDir)
    git.init()
    git.addRemote("publisher", origin)
    git.config("user.name", "Test")
    git.config("user.email", "test@example.org")
    git.commit("First [TOOL-1]", "Ada", "ada@example.org", "Ada", "ada@example.org")
    runProcess(listOf("git", "tag", "-a", "v1", "-m", "first"), projectDir, mapOf("GIT_COMMITTER_DATE" to "2001-01-01T00:00:00Z"))
    git.commit("Second [TOOL-2]", "Bob", "bob@example.org", "Bob", "bob@example.org")
    git.newAnnotatedTag("v2", "HEAD", null, null)
    runProcess(listOf("git", "push", "publisher", "--tags"), projectDir)
    runProcess(listOf("git", "tag", "-d", "v1"), projectDir)
    runProcess(listOf("git", "tag", "excluded"), projectDir)
    """{"requireFreshTags":true,"tagRegex":"v[0-9]+"}""".writeToFile("$projectDir/.digger")
}

internal fun restoreV1(projectDir: String) {
    runProcess(listOf("git", "fetch", "--no-tags", "publisher", "tag", "v1"), projectDir)
}
