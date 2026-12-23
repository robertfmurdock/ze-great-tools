package com.zegreatrob.tools.tagger

import org.gradle.testkit.runner.GradleRunner
import java.io.File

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
    ) {
        enableTransparency = showCommands == true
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

    override fun execute(): TestResult {
        val runner = GradleRunner.create()
        runner.withPluginClasspath()
        runner.forwardOutput()
        val args = if (enableTransparency) listOf("calculateVersion") else listOf("calculateVersion", "--warn")
        runner.withArguments(args)
        runner.withProjectDir(File(projectDir))
        return try {
            val result = runner.build()
            val lines = result.output
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toList()

            val version = lines.firstOrNull().orEmpty()
            val remainingLines = lines.drop(1)
            val (warningLines, detailLines) = remainingLines.partition { it.startsWith("⚠️") }

            TestResult.Success(version, detailLines.joinToString("\n"), warningLines)
        } catch (e: Exception) {
            TestResult.Failure(e.message!!)
        }
    }
}
