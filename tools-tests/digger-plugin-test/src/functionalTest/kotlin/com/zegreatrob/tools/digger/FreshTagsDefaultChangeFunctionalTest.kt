package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.initializeGitRepo
import com.zegreatrob.tools.test.git.removeDirectory
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

// Both reports share one extension and can run in parallel under the configuration cache.
class FreshTagsDefaultChangeFunctionalTest {
    private lateinit var projectDir: String

    @BeforeTest
    fun prepare() {
        projectDir = createTempDirectory()
        File(projectDir, "settings.gradle").writeText("")
        File(projectDir, ".gitignore").writeText(".gradle\nbuild\n")
        File(projectDir, "build.gradle.kts").writeText("plugins { id(\"com.zegreatrob.tools.digger\") }\n")
        initializeGitRepo(projectDir, projectDir, setOf("settings.gradle", "build.gradle.kts", ".gitignore"), listOf("init"))
    }

    @AfterTest
    fun cleanup() = removeDirectory(projectDir)

    private fun storeAndReuse(vararg tasks: String = arrayOf("currentContributionData", "allContributionData")) = List(2) {
        GradleRunner.create().withProjectDir(File(projectDir)).withPluginClasspath()
            .withArguments(*tasks, "--configuration-cache", "--parallel")
            .build().output
    }

    private fun List<String>.assertSecondReusedTheConfigurationCache() = last()
        .contains("Reusing configuration cache").assertIsEqualTo(true, last())

    private fun String.defaultChangeWarnings() = lines().count { DiggerCore.FRESH_TAGS_DEFAULT_CHANGE in it }

    @Test
    fun omittedSettingWarnsOnceForEachReportWhenTheConfigurationCacheIsStoredAndReused() = setup(object {}) exercise {
        storeAndReuse()
    } verify { outputs ->
        outputs.assertSecondReusedTheConfigurationCache()
        outputs.map { it.defaultChangeWarnings() }.assertIsEqualTo(listOf(2, 2), outputs.joinToString("\n"))
    }

    @Test
    fun finalizedDefaultWarnsForTasksTheBuildRegistersItself() = setup(object {}) {
        File(projectDir, "build.gradle.kts").appendText(
            """
            digger.requireFreshTags.finalizeValue()
            abstract class CallsTheExtension : DefaultTask() {
                @get:Internal lateinit var extension: Any
                @TaskAction fun report() {
                    // TestKit cannot load plugin types in a script restored from the configuration cache.
                    listOf("currentContributionData", "allContributionData").forEach { extension.javaClass.getMethod(it).invoke(extension) }
                }
            }
            tasks.register<CallsTheExtension>("callsTheExtension") { extension = project.digger }
            tasks.register<com.zegreatrob.tools.digger.CurrentContributionData>("anotherReport") {
                diggerExtension = project.digger
                outputFile.set(layout.buildDirectory.file("another.json"))
            }
            """.trimIndent(),
        )
    } exercise {
        storeAndReuse("callsTheExtension", "anotherReport")
    } verify { outputs ->
        outputs.assertSecondReusedTheConfigurationCache()
        outputs.map { it.defaultChangeWarnings() }.assertIsEqualTo(listOf(3, 3), outputs.joinToString("\n"))
    }

    @Test
    fun readingTheDefaultBeforePinningFalseStillWarnsOnBothReports() = setup(object {}) {
        File(projectDir, "build.gradle.kts").appendText(
            """
            digger {
                requireFreshTags.get()
                requireFreshTags.set(false)
            }
            """.trimIndent(),
        )
    } exercise {
        GradleRunner.create().withProjectDir(File(projectDir)).withPluginClasspath()
            .withArguments("currentContributionData", "allContributionData", "--parallel").build()
    } verify { result ->
        result.output.defaultChangeWarnings().assertIsEqualTo(2, result.output)
    }

    @Test
    fun explicitFalseDoesNotWarnWhenTheConfigurationCacheIsStoredAndReused() = setup(object {}) {
        File(projectDir, "build.gradle.kts").appendText("digger { requireFreshTags.set(false) }\n")
    } exercise {
        storeAndReuse()
    } verify { outputs ->
        outputs.assertSecondReusedTheConfigurationCache()
        outputs.map { it.defaultChangeWarnings() }.assertIsEqualTo(listOf(0, 0), outputs.joinToString("\n"))
    }
}
