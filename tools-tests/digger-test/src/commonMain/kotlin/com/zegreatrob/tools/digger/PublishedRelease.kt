package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.model.Contribution

internal fun publishReleasesAndRemoveLocalV1(origin: String, projectDir: String) {
    runProcess(listOf("git", "init", "--bare"), origin)
    publish(origin, projectDir, lightweight = false)
    runProcess(listOf("git", "tag", "-d", "v1"), projectDir)
    runProcess(listOf("git", "tag", "excluded"), projectDir)
    """{"requireFreshTags":true,"tagRegex":"v[0-9]+"}""".writeToFile("$projectDir/.digger")
}

internal fun restoreV1(projectDir: String) {
    runProcess(listOf("git", "fetch", "--no-tags", "publisher", "tag", "v1"), projectDir)
}

internal fun cloneReleases(root: String, projectDir: String, lightweight: Boolean = true) {
    val origin = "$root/releases.git"
    runProcess(listOf("git", "init", "--bare", origin), root)
    publish(origin, root, lightweight)
    runProcess(listOf("git", "clone", origin, projectDir), root)
    check(runProcess(listOf("git", "rev-parse", "v1^{}"), projectDir) == runProcess(listOf("git", "rev-parse", "HEAD^"), projectDir))
}

private fun publish(origin: String, projectDir: String, lightweight: Boolean) {
    val git = GitAdapter(projectDir)
    git.init()
    git.addRemote("publisher", origin)
    git.config("user.name", "Test")
    git.config("user.email", "test@example.org")
    git.commit("First [TOOL-1]", "Ada", "ada@example.org", "Ada", "ada@example.org")
    if (lightweight) {
        runProcess(listOf("git", "tag", "v1"), projectDir)
    } else {
        runProcess(listOf("git", "tag", "-a", "v1", "-m", "first"), projectDir, mapOf("GIT_COMMITTER_DATE" to "2001-01-01T00:00:00Z"))
    }
    git.commit("Second [TOOL-2]", "Bob", "bob@example.org", "Bob", "bob@example.org")
    git.newAnnotatedTag("v2", "HEAD", null, null)
    runProcess(listOf("git", "push", "publisher", "--tags", "HEAD"), projectDir)
}

internal fun replaceLightweightV1WithAnnotationAtSameCommit(projectDir: String) {
    runProcess(listOf("git", "tag", "-d", "v1"), projectDir)
    GitAdapter(projectDir).newAnnotatedTag("v1", "HEAD^", "Ada", "ada@example.org")
    runProcess(listOf("git", "push", "origin", "+refs/tags/v1"), projectDir)
}

internal data class ReleaseCredit(val tag: String?, val authors: List<String>, val stories: List<String>, val hasTagDate: Boolean)

internal data class ReleaseReports(
    val defaults: List<ReleaseCredit>,
    val explicitFalseOverTrue: List<ReleaseCredit>,
    val explicitTrueOverFalse: List<ReleaseCredit>,
)

internal data class ReleaseComparison(val local: ReleaseReports, val verified: ReleaseReports) {
    fun assertBoth(expected: ReleaseReports) {
        local.assertIsEqualTo(expected, "Local tags")
        verified.assertIsEqualTo(expected, "Verified tags")
    }
}

internal fun SetupWithOverrides.localAndVerifiedReports(projectDir: String, report: () -> List<Contribution>) = ReleaseComparison(
    local = reportsByTagSetting(projectDir, verify = false, report),
    verified = reportsByTagSetting(projectDir, verify = true, report),
)

private fun SetupWithOverrides.reportsByTagSetting(
    projectDir: String,
    verify: Boolean,
    report: () -> List<Contribution>,
): ReleaseReports {
    fun credits(fileSetting: Boolean?, explicit: Boolean?): List<ReleaseCredit> {
        val setting = fileSetting?.let { ""","annotatedTagsOnly":$it""" }.orEmpty()
        """{"requireFreshTags":$verify$setting}""".writeToFile("$projectDir/.digger")
        setupWithOverrides(annotatedTagsOnly = explicit)
        return report().map { ReleaseCredit(it.tagName, it.authors, it.storyIds, it.tagDateTime != null) }
    }
    return ReleaseReports(
        defaults = credits(fileSetting = null, explicit = null),
        explicitFalseOverTrue = credits(fileSetting = true, explicit = false),
        explicitTrueOverFalse = credits(fileSetting = false, explicit = true),
    )
}
