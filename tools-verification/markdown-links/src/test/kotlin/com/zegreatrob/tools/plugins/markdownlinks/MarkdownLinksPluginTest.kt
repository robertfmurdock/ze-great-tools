package com.zegreatrob.tools.plugins.markdownlinks

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test

class MarkdownLinksPluginTest {
    @TempDir
    lateinit var directory: File

    private fun git(vararg args: String) {
        ProcessBuilder("git", *args).directory(directory).inheritIO().start().waitFor()
            .let { if (it != 0) error("git ${args.joinToString(" ")} exited $it") }
    }

    @Test
    fun checkFailsOnBrokenLinksInTrackedMarkdownOnly() = setup(object {
        init {
            directory.resolve("settings.gradle.kts").writeText("""rootProject.name = "fixture"""")
            directory.resolve("build.gradle.kts").writeText(
                """
                plugins {
                    base
                    id("com.zegreatrob.tools.plugins.markdown-links")
                }
                """.trimIndent(),
            )
            directory.resolve("guide.md").writeText("See [setup](missing.md).")
            git("init", "--quiet")
            git("add", "guide.md")
            directory.resolve("draft.md").writeText("See [notes](absent.md).")
        }
    }) exercise {
        GradleRunner.create()
            .withProjectDir(directory)
            .withPluginClasspath()
            .withArguments("check")
            .buildAndFail()
    } verify { result ->
        result.output.lines()
            .filter { it.contains(".md:") }
            .assertIsEqualTo(listOf("guide.md:1: missing file `missing.md`"))
    }
}
