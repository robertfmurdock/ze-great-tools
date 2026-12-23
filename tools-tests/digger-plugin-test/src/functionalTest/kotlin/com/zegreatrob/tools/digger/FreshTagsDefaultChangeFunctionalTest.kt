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

    private fun storeAndReuse() = List(2) {
        GradleRunner.create().withProjectDir(File(projectDir)).withPluginClasspath()
            .withArguments("currentContributionData", "allContributionData", "--configuration-cache", "--parallel")
            .build().output
    }

    private fun String.defaultChangeWarnings() = lines().count { DiggerCore.FRESH_TAGS_DEFAULT_CHANGE in it }

    @Test
    fun omittedSettingWarnsOnceForEachReportWhenTheConfigurationCacheIsStoredAndReused() = setup(object {}) exercise {
        storeAndReuse()
    } verify { outputs ->
        outputs.map { it.defaultChangeWarnings() }.assertIsEqualTo(listOf(2, 2), outputs.joinToString("\n"))
    }

    @Test
    fun explicitFalseDoesNotWarnWhenTheConfigurationCacheIsStoredAndReused() = setup(object {}) {
        File(projectDir, "build.gradle.kts").appendText("digger { requireFreshTags.set(false) }\n")
    } exercise {
        storeAndReuse()
    } verify { outputs ->
        outputs.map { it.defaultChangeWarnings() }.assertIsEqualTo(listOf(0, 0), outputs.joinToString("\n"))
    }
}
