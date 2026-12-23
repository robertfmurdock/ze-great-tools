package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.digger.model.Contribution
import com.zegreatrob.tools.test.git.initializeGitRepo

internal fun cloneShallowRelease(origin: String, projectDir: String) {
    val repo = initializeGitRepo(
        directory = origin,
        remoteUrl = null,
        addFileNames = emptySet(),
        commits = listOf("Initial", "Hidden [TOOL-167]\n\nCo-authored-by: Ada <ada@example.org>", "Tip [TOOL-168]"),
    )
    repo.config("user.name", "Test")
    repo.config("user.email", "test@example.org")
    runProcess(listOf("git", "tag", "-a", "v1", "-m", "first", "HEAD~2"), origin, mapOf("GIT_COMMITTER_DATE" to "2001-01-01T00:00:00Z"))
    repo.newAnnotatedTag("v2", "HEAD", null, null)
    runProcess(listOf("git", "clone", "--depth=1", "file://$origin", "."), projectDir)
}

internal fun fetchFullHistoryAndTags(projectDir: String) {
    runProcess(listOf("git", "fetch", "--unshallow", "--tags"), projectDir)
}

internal fun verifyReleaseRecovery(shallow: Contribution?, restored: Contribution?, before: String, after: String) {
    shallow?.tagName.assertIsEqualTo("v2")
    shallow?.storyIds.assertIsEqualTo(listOf("TOOL-168"))
    shallow?.authors?.contains("ada@example.org").assertIsEqualTo(false)
    restored?.tagName.assertIsEqualTo("v2")
    restored?.storyIds?.toSet().assertIsEqualTo(setOf("TOOL-167", "TOOL-168"))
    restored?.authors?.contains("ada@example.org").assertIsEqualTo(true)
    before.lines().filter { "checkout is shallow" in it }.assertIsEqualTo(
        listOf("WARNING: This checkout is shallow. Digger may omit stories and credits. Fetch full history and tags, then rerun Digger."),
    )
    after.contains("checkout is shallow").assertIsEqualTo(false)
}
