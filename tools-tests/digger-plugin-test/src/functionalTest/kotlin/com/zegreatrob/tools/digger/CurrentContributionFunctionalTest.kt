package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.json.ContributionParser.parseContribution
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import kotlin.test.Test

class CurrentContributionFunctionalTest : CurrentContributionTestSpec {
    override lateinit var projectDir: String

    private val buildFile by lazy { "$projectDir/build.gradle.kts" }
    private val settingsFile by lazy { "$projectDir/settings.gradle" }
    private val ignoreFile by lazy { "$projectDir/.gitignore" }

    override val addFileNames by lazy {
        setOf(
            settingsFile.split("/").last(),
            buildFile.split("/").last(),
            ignoreFile.split("/").last(),
        )
    }

    private fun setup() {
        File(settingsFile).writeText("includeBuild(\"\${System.getProperty(\"user.dir\")}/../../tools\")")
        File(ignoreFile).writeText(".gradle")
    }

    private var enableTransparency: Boolean = false

    @Test
    fun diggerFileConfiguresCurrentContribution() = setup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login TICKET-75"))
        File(projectDir, ".digger").writeText(
            """{"minorRegex":"feat:","storyIdRegex":"(?<storyId>TICKET-[0-9]+)"}""",
        )
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        val contribution = parseContribution(result.data)
        contribution?.semver.assertIsEqualTo("Minor")
        contribution?.storyId.assertIsEqualTo("TICKET-75")
    }

    @Test
    fun taggerFileTakesPrecedenceOverSharedFile() = setup(object {}) {
        setupWithDefaults()
        initializeGitRepo(commits = listOf("feat: improve login"))
        File(projectDir, ".tagger").writeText("""{"minorRegex":"feat:"}""")
        File(projectDir, ".zgt").writeText("""{"minorRegex":"fix:"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        parseContribution(result.data)
            ?.semver
            .assertIsEqualTo("Minor")
    }

    @Test
    fun extensionOverridesDiggerFile() = setup(object {}) {
        setupWithOverrides(minorRegex = "feat:")
        initializeGitRepo(commits = listOf("feat: improve login"))
        File(projectDir, ".digger").writeText("""{"minorRegex":"bug:"}""")
    } exercise {
        runCurrentContributionData()
    } verify { result ->
        parseContribution(result.data)
            ?.semver
            .assertIsEqualTo("Minor")
    }

    override fun setupWithDefaults() {
        enableTransparency = false
        setup()
        File(buildFile).writeText(
            """
            plugins {
                id("com.zegreatrob.tools.digger")
            }
            """.trimIndent(),
        )
    }

    override fun setupWithOverrides(
        label: String?,
        majorRegex: String?,
        minorRegex: String?,
        patchRegex: String?,
        noneRegex: String?,
        storyRegex: String?,
        easeRegex: String?,
        tagRegex: String?,
        showCommands: Boolean?,
    ) {
        enableTransparency = showCommands == true
        setup()
        File(buildFile).writeText(
            """
            plugins {
                id("com.zegreatrob.tools.digger")
            }
            digger {
                ${if (label != null) "label.set(\"$label\")" else ""}
                ${if (majorRegex != null) "majorRegex.set(Regex(\"${majorRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (minorRegex != null) "minorRegex.set(Regex(\"${minorRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (patchRegex != null) "patchRegex.set(Regex(\"${patchRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (noneRegex != null) "noneRegex.set(Regex(\"${noneRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (storyRegex != null) "storyIdRegex.set(Regex(\"${storyRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (easeRegex != null) """easeRegex.set(Regex("${easeRegex.replace("\\", "\\\\")}"))""" else ""}
                ${if (tagRegex != null) """tagRegex.set(Regex("${tagRegex.replace("\\", "\\\\")}"))""" else ""}
                ${if (showCommands != null) "showCommands.set($showCommands)" else ""}
            }
            """.trimIndent(),
        )
    }

    override fun runCurrentContributionData(): CurrentContributionTestSpec.CurrentContributionDataResult {
        val currentOutput by lazy { "$projectDir/build/digger/current.json" }
        val args = if (enableTransparency) listOf("currentContributionData") else listOf("currentContributionData", "-q")
        val output = GradleRunner.create()
            .forwardOutput()
            .withArguments(args)
            .withProjectDir(File(projectDir))
            .build()
            .output
        return CurrentContributionTestSpec.CurrentContributionDataResult(
            output = output,
            data = File(currentOutput).readText(),
        )
    }
}
