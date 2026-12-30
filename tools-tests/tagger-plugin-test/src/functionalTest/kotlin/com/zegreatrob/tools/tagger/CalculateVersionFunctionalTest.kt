package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import kotlin.test.Test

class CalculateVersionFunctionalTest : CalculateVersionConventionFileTestSpec {
    override lateinit var projectDir: String

    private val buildFile by lazy { "$projectDir/${"build.gradle.kts"}" }
    private val settingsFile by lazy { "$projectDir/${"settings.gradle"}" }
    private val ignoreFile by lazy { "$projectDir/${".gitignore"}" }
    override val addFileNames: Set<String>
        get() = setOf(buildFile, settingsFile, ignoreFile).map { it.split("/").last() }.toSet()

    private var enableTransparency: Boolean = false

    private fun setup() {
        File(settingsFile).writeText("")
        File(ignoreFile).writeText(".gradle")
    }

    override fun configureWithDefaults() {
        enableTransparency = false
        setup()
        File(buildFile).writeText(
            """
            plugins {
                id("com.zegreatrob.tools.tagger")
            }
            tagger {
                releaseBranch = "master"
            }
            """.trimIndent(),
        )
    }

    override fun configureWithOverrides(
        implicitPatch: Boolean?,
        allowDetachedHead: Boolean?,
        majorRegex: String?,
        minorRegex: String?,
        patchRegex: String?,
        versionRegex: String?,
        noneRegex: String?,
        forceSnapshot: Boolean?,
        warningsAsErrors: Boolean?,
        showCommands: Boolean?,
        provenance: String?,
    ) {
        enableTransparency = showCommands != null
        setup()
        File(buildFile).writeText(
            """
            plugins {
                id("com.zegreatrob.tools.tagger")
            }
            tagger {
                releaseBranch = "master"
                ${if (implicitPatch != null) "implicitPatch.set($implicitPatch)" else ""}
                ${if (allowDetachedHead != null) "allowDetachedHead = $allowDetachedHead" else ""}
                ${if (majorRegex != null) "majorRegex.set(Regex(\"${majorRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (minorRegex != null) "minorRegex.set(Regex(\"${minorRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (patchRegex != null) "patchRegex.set(Regex(\"${patchRegex.replace("\\", "\\\\")}\"))" else ""}
                ${if (noneRegex != null) "noneRegex.set(Regex(\"${noneRegex.replace("\\", "\\\\")}\"))" else ""}
                ${
                if (versionRegex != null) {
                    "versionRegex.set(Regex(\"${
                        versionRegex.replace(
                            "\\",
                            "\\\\",
                        )
                    }\"))"
                } else {
                    ""
                }
            }
                ${if (forceSnapshot != null) "forceSnapshot.set($forceSnapshot)" else ""}
                ${if (warningsAsErrors != null) "warningsAsErrors.set($warningsAsErrors)" else ""}
                ${if (provenance != null) "provenance.set(\"$provenance\")" else ""}
                ${if (showCommands != null) "showCommands.set($showCommands)" else ""}
            }
            """.trimIndent(),
        )
    }

    override fun injectWarning(message: String) {
        File(buildFile).appendText(
            """

            tasks.named<com.zegreatrob.tools.tagger.CalculateVersion>("calculateVersion") {
                @OptIn(com.zegreatrob.tools.InternalToolsApi::class)
                configurationWarnings.add("$message")
            }
            """.trimIndent(),
        )
    }

    override fun execute(): TestResult = ConfigFileFunctionalTestSupport.calculateVersion(projectDir, enableTransparency)

    @Test
    fun normalRunWarnsOnStdout() = setup(object {}) {
        configureWithOverrides(provenance = "disabled")
        injectWarning("Synthetic warning")
        initializeGitRepo(commits = listOf("init", "[patch] change"), initialTag = "1.2.0")
    } exercise {
        runner("calculateVersion").buildCapturingStreams()
    } verify { normal ->
        normal.stdout.lines().filter { "Synthetic warning" in it }.assertIsEqualTo(listOf("WARNING: Synthetic warning"), normal.stdout)
        normal.stderr.assertIsEqualTo("")
    }

    @Test
    fun quietRunPrintsOnlyTheVersionAndWarnsOnStderr() = setup(object {}) {
        configureWithOverrides(provenance = "disabled")
        injectWarning("Synthetic warning")
        initializeGitRepo(commits = listOf("init", "[patch] change"), initialTag = "1.2.0")
    } exercise {
        runner("calculateVersion", "-q").buildCapturingStreams()
    } verify { quiet ->
        quiet.assertIsEqualTo(Streams(stdout = "1.2.1\n", stderr = "WARNING: Synthetic warning\n"))
    }

    private fun runner(vararg arguments: String) = GradleRunner.create().withPluginClasspath()
        .withProjectDir(File(projectDir)).withArguments(*arguments)
}
