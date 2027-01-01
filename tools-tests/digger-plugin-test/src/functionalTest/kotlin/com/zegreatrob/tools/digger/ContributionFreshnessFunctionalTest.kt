package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.GitAdapter
import com.zegreatrob.tools.test.git.addCommitWithMessage
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.removeDirectory
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

class ContributionFreshnessFunctionalTest {
    private lateinit var projectDir: String
    private lateinit var git: GitAdapter

    @BeforeTest
    fun prepare() {
        projectDir = createTempDirectory()
        File(projectDir, "settings.gradle").writeText("")
        File(projectDir, ".gitignore").writeText(".gradle\nbuild\n")
        writeLabel("before")
        git = initializeGitRepo(projectDir, projectDir, setOf("settings.gradle", "build.gradle.kts", ".gitignore"), listOf("init", "[patch] change"), "1.0.0")
    }

    @AfterTest
    fun cleanup() = removeDirectory(projectDir)

    @Test
    fun unavailablePublisherBlocksBothExportsByDefault() = assertUnavailablePublisherBlocksExports("")

    @Test
    fun extensionRequiresPublisherBeforeEitherTaskExportsCredits() = assertUnavailablePublisherBlocksExports("requireFreshTags.set(true)")

    private fun assertUnavailablePublisherBlocksExports(verification: String) = setup(object {
        val envFile = File(projectDir, "github-env")
    }) {
        git.addRemote("releases", "$projectDir/unavailable")
        File(projectDir, "build.gradle.kts").appendText(
            """

            digger {
                $verification
                tagRemote.set("releases")
            }
            """.trimIndent(),
        )
        envFile.writeText("existing")
    } exercise {
        runner()
            .withArguments("currentContributionData", "allContributionData", "--continue", "-PexportToGithub")
            .withEnvironment(System.getenv() + ("GITHUB_ENV" to envFile.absolutePath))
            .buildAndFail()
    } verify { result ->
        result.task(":currentContributionData")
            ?.outcome
            .assertIsEqualTo(TaskOutcome.FAILED)
        result.task(":allContributionData")
            ?.outcome
            .assertIsEqualTo(TaskOutcome.FAILED)
        result.output.contains("Cannot verify release tags").assertIsEqualTo(true, result.output)
        File(projectDir, "build/digger/current.json").exists().assertIsEqualTo(false)
        File(projectDir, "build/digger/all.json").exists().assertIsEqualTo(false)
        envFile.readText().assertIsEqualTo("existing")
    }

    @Test
    fun allContributionDataReflectsChangedLabel() = setup(object {
        val output = File(projectDir, "build/digger/all.json")
    }) {
        runTask("allContributionData", "--no-build-cache")
        writeLabel("after")
    } exercise {
        runTask("allContributionData", "--no-build-cache")
        val normal = output.readText()
        runTask("allContributionData", "--rerun", "--no-build-cache")
        normal to output.readText()
    } verify { (normal, fresh) ->
        normal.contains("\"label\":\"after\"").assertIsEqualTo(true)
        normal.assertIsEqualTo(fresh)
    }

    @Test
    fun allContributionDataDoesNotRestoreStaleCachedOutput() = setup(object {
        val output = File(projectDir, "build/digger/all.json")
    }) {
        runTask("allContributionData", "--build-cache")
        writeLabel("after")
        check(output.delete()) { "Expected initial output to exist" }
    } exercise {
        runTask("allContributionData", "--build-cache")
        output.readText()
    } verify { result ->
        result.contains("\"label\":\"after\"").assertIsEqualTo(true)
    }

    @Test
    fun contributionTasksReflectNewCommitWithBuildCacheEnabled() = setup(object {
        val all = File(projectDir, "build/digger/all.json")
        val current = File(projectDir, "build/digger/current.json")
        val head = File(projectDir, "build/digger/head")
    }) {
        runTask("allContributionData", "currentContributionData", "--build-cache")
        File(projectDir, "new.txt").writeText("new contribution")
        git.add(files = arrayOf("new.txt"))
    } exercise {
        val commit = git.addCommitWithMessage("[NEW-123] new contribution")
        runTask("allContributionData", "currentContributionData", "--build-cache")
        val normal = listOf(all.readText(), current.readText(), head.readText())
        runTask("allContributionData", "--rerun", "currentContributionData", "--rerun", "--no-build-cache")
        Triple(commit.id, normal, listOf(all.readText(), current.readText(), head.readText()))
    } verify { (commit, normal, fresh) ->
        val (all, current, head) = normal
        all.contains(commit).assertIsEqualTo(true)
        current.contains(commit).assertIsEqualTo(true)
        head.assertIsEqualTo(commit)
        normal.assertIsEqualTo(fresh)
    }

    @Test
    fun contributionTasksReflectTagAddedAtSameHead() = setup(object {
        val all = File(projectDir, "build/digger/all.json")
        val current = File(projectDir, "build/digger/current.json")
        val nextTagDate = git.listTags().single().dateTime + 1.seconds
        val tagWriter = GitAdapter(projectDir, env = mapOf("GIT_COMMITTER_DATE" to nextTagDate.toString()))
    }) {
        runTask("allContributionData", "currentContributionData", "--no-build-cache")
    } exercise {
        tagWriter.newAnnotatedTag("2.0.0", "HEAD", "Funky Testerson", "funk@test.io")
        runTask("allContributionData", "currentContributionData", "--no-build-cache")
        val normal = all.readText() to current.readText()
        runTask("allContributionData", "--rerun", "currentContributionData", "--rerun", "--no-build-cache")
        normal to (all.readText() to current.readText())
    } verify { (normal, fresh) ->
        val (all, current) = normal
        all.contains("\"tagName\":\"2.0.0\"").assertIsEqualTo(true)
        current.contains("\"tagName\":\"2.0.0\"").assertIsEqualTo(true)
        normal.assertIsEqualTo(fresh)
    }

    @Test
    fun contributionTasksExportOnEveryInvocation() = setup(object {
        val envFile = File(projectDir, "github-env")
        val environment = System.getenv() + ("GITHUB_ENV" to envFile.absolutePath)
    }) {
        runTask("allContributionData", "currentContributionData")
        runExport(environment)
        writeLabel("after")
        envFile.writeText("")
    } exercise {
        runExport(environment)
        envFile.readText()
    } verify { exported ->
        val records = exported.lines().filter { it.isNotEmpty() }.associate { it.substringBefore('=') to it.substringAfter('=') }
        records.keys.assertIsEqualTo(setOf("DIGGER_ALL_CONTRIBUTION_DATA", "DIGGER_CONTRIBUTION_DATA"))
        records["DIGGER_ALL_CONTRIBUTION_DATA"]?.contains("\"label\":\"after\"").assertIsEqualTo(true)
        records["DIGGER_CONTRIBUTION_DATA"]?.contains("\"label\":\"after\"").assertIsEqualTo(true)
    }

    private fun writeLabel(label: String) {
        File(projectDir, "build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.digger") }
            digger { label.set("$label") }
            """.trimIndent(),
        )
    }

    private fun runTask(vararg arguments: String) = runner()
        .withArguments(*arguments)
        .build()

    private fun runExport(environment: Map<String, String>) = runner()
        .withArguments("allContributionData", "currentContributionData", "-PexportToGithub", "--build-cache")
        .withEnvironment(environment)
        .build()

    private fun runner() = GradleRunner.create()
        .withProjectDir(File(projectDir))
        .withPluginClasspath()
}
