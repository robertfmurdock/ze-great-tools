package com.zegreatrob.tools.digger

import org.gradle.testkit.runner.GradleRunner
import java.io.File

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
        File(settingsFile).writeText("")
        File(ignoreFile).writeText(".gradle")
    }

    private var enableTransparency: Boolean = false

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
        versionRegex: String?,
        annotatedTagsOnly: Boolean?,
        showCommands: Boolean?,
        requireFreshTags: Boolean?,
    ) {
        // Quiet runs hide Git commands whatever the setting, so they cannot show that it works.
        enableTransparency = showCommands != null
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
                ${if (versionRegex != null) """versionRegex.set(Regex("${versionRegex.replace("\\", "\\\\")}"))""" else ""}
                ${if (annotatedTagsOnly != null) "annotatedTagsOnly.set($annotatedTagsOnly)" else ""}
                ${if (showCommands != null) "showCommands.set($showCommands)" else ""}
                ${if (requireFreshTags != null) "requireFreshTags.set($requireFreshTags)" else ""}
            }
            """.trimIndent(),
        )
    }

    override fun runCurrentContributionData(): CurrentContributionTestSpec.CurrentContributionDataResult {
        val currentOutput by lazy { "$projectDir/build/digger/current.json" }
        val args = if (enableTransparency) listOf("currentContributionData") else listOf("currentContributionData", "-q")
        val output = GradleRunner.create()
            .withPluginClasspath()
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

    override fun runCurrentContributionDataExpectingFailure(): String = GradleRunner.create()
        .withPluginClasspath()
        .withArguments("currentContributionData", "-q")
        .withProjectDir(File(projectDir))
        .buildAndFail()
        .output
}
