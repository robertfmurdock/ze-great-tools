package com.zegreatrob.tools.archive

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.readReleaseRecord
import com.zegreatrob.tools.writeDecisions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class CoordinatedEvidenceTest {
    @TempDir lateinit var root: File

    @Test
    fun `reviewed pre-archive bytes cannot override contradictory delivery history`() = setup(History()) {
        statuses = """
            [[{"context":"distribution/2.0.0/Central","state":"success"},
              {"context":"distribution/1.0.0/Central","state":"failure"}]]
        """.trimIndent()
    } exercise {
        runCatching { github.coordinatedEvidence(producers, report.digest(), ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("FAILED Central delivery of example:lib:1.0.0. Verify the original distribution.")
    }

    @Test
    fun `a mixed baseline binds the complete producer set through approval`() = setup(History("2.0.0")) {
        prepareStage("3.0.0")
    } exercise {
        approval.plan("3.0.0", ::get)
        approval.stage("3.0.0", ::get)
        approval.approve("3.0.0", ::get)
        val split = CoordinatedApproval(github, setOf("plugins"), report.digest(), records)
        runCatching { split.approve("3.0.0", ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Expected all Maven producers [libraries, plugins]")
        downloads.assertIsEqualTo(listOf("2", "1"))
    }

    @Test
    fun `missing post-bootstrap history cannot inherit reviewed uniform delivery`() = setup(History()) {
        statuses = """[[{"context":"distribution/3.0.0/Central","state":"success"}]]"""
    } exercise {
        runCatching { github.coordinatedEvidence(producers, report.digest(), ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Missing Central delivery of example:plugin:2.0.0. Verify the original distribution.")
    }

    @Test
    fun `staging refuses a substituted repository even when the published archive is unchanged`() = setup(History()) {
        approval.plan("4.0.0", ::get)
        library.appendText("replaced")
    } exercise {
        runCatching { approval.stage("4.0.0", ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Restore signed example/lib/1.0.0/lib-1.0.0.pom from 3.0.0")
        records.resolve("github-stage").exists().assertIsEqualTo(false)
    }

    @Test
    fun `central success cannot mask a conflicting item history from a different distribution contract`() = setup(History()) {
        statuses = """
            [[{"context":"distribution/2.0.0/Central/example:plugin","state":"pending"},
              {"context":"distribution/2.0.0/Central","state":"success"}]]
        """.trimIndent()
    } exercise {
        runCatching { github.coordinatedEvidence(producers, report.digest(), ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Unexpected per-item Central history for 2.0.0")
    }

    @Test
    fun `matching owners and roles cannot substitute different bytes for the reviewed uniform release`() = setup(History()) {
        report.writeText(report.readText().replace(library.digest(), "f".repeat(64)))
    } exercise {
        runCatching { github.coordinatedEvidence(producers, report.digest(), ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Uniform report differs for example:lib:1.0.0")
    }

    @Test
    fun `replacing the selecting asset after staging invalidates approval despite identical retained bytes`() = setup(History()) {
        prepareStage("4.0.0")
        approval.plan("4.0.0", ::get)
        approval.stage("4.0.0", ::get)
        originId = 22
    } exercise {
        runCatching { approval.approve("4.0.0", ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("GitHub evidence changed since planning. Repeat planSelectivePublication.")
        downloads.assertIsEqualTo(listOf("3", "1", "2", "22"))
    }

    @Test
    fun `an all retained release cannot conceal an interrupted upload at the selecting release`() = setup(History()) {
        statuses = """[[{"context":"distribution/2.0.0/Central","state":"pending"}]]"""
    } exercise {
        runCatching { github.coordinatedEvidence(producers, report.digest(), ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("PENDING Central delivery of example:plugin:2.0.0. Verify the original distribution.")
    }

    private inner class History(version: String = "3.0.0") {
        val producers = setOf("libraries", "plugins")
        val current = root.resolve("current").apply { mkdirs() }.historicalArchive()
        val previous = root.resolve("previous").apply { mkdirs() }.historicalArchive("2.0.0")
        val selected = if (version == "3.0.0") current else previous
        val baseline = root.resolve("baseline").also { recoverSelectiveArchive(selected, version, selected.digest(), it) }
        val library = baseline.resolve("repository/example/lib/1.0.0/lib-1.0.0.pom")
        val report = root.resolve("publication-fingerprints.tsv").apply {
            val libraries = current.parentFile.resolve("libraries.tsv").readText()
                .replace("\t1\t${"a".repeat(64)}", "\t${library.length()}\t${library.digest()}")
            writeText(libraries + current.parentFile.resolve("plugins.tsv").readLines().last() + "\n")
        }
        val github = GitHubComparison("owner/repo", version, "a".repeat(40), baseline)
        val records = root.resolve("records").apply { mkdirs() }
        val approval = CoordinatedApproval(github, producers, report.digest(), records)
        var statuses = """[[{"context":"distribution/2.0.0/Central","state":"success"}]]"""
        var originId = 2
        val downloads = mutableListOf<String>()

        fun prepareStage(candidate: String) {
            records.historicalArchive(candidate)
            records.resolve("staging.txt").writeText("planned")
            records.resolve("plan.tsv").writeDecisions(records.resolve("release.record").readReleaseRecord().assignments)
        }

        fun get(path: String, target: File?): String {
            val request = path.removePrefix("repos/owner/repo/")
            val sha = "a".repeat(40)
            val tag = request.substringAfterLast('/')
            return when {
                request.startsWith("git/ref/tags/") -> """{"object":{"type":"commit","sha":"$sha"}}"""

                request.startsWith("releases/tags/") -> """{"tag_name":"$tag","id":${tag.first()},"draft":false,"immutable":true,"prerelease":false,"published_at":"2026-01-01T00:00:00Z"}"""

                request.startsWith("commits/$sha/statuses?") -> statuses

                request.startsWith("releases/assets/") -> {
                    downloads.add(tag)
                    when (tag) {
                        "3" -> current
                        originId.toString() -> previous
                        "1" -> report
                        else -> error(path)
                    }.copyTo(requireNotNull(target), overwrite = true)
                    ""
                }

                else -> {
                    val (id, file) = when (request) {
                        "releases/1/assets?per_page=100" -> 1 to report
                        "releases/2/assets?per_page=100" -> originId to previous
                        "releases/3/assets?per_page=100" -> 3 to current
                        else -> error(path)
                    }
                    """[[{"name":"${file.name}","id":$id,"state":"uploaded","size":${file.length()},"digest":"sha256:${file.digest()}"}]]"""
                }
            }
        }
    }
}
