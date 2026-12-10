package com.zegreatrob.tools.plugins.markdownlinks

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test

class MarkdownLinkCheckerTest {
    @TempDir
    lateinit var root: File

    private fun write(
        path: String,
        content: String,
    ) = root.resolve(path).apply {
        parentFile.mkdirs()
        writeText(content.trimIndent())
    }

    @Test
    fun missingRelativeFileIsReportedWithItsLine() = setup(object {
        init {
            write(
                "docs/guide.md",
                """
                # Guide

                See [the setup](../setup.md).
                """,
            )
        }
    }) exercise {
        MarkdownLinkChecker(root).brokenLinks(listOf("docs/guide.md"))
    } verify { result ->
        result.assertIsEqualTo(
            listOf(BrokenLink("docs/guide.md", 3, "../setup.md", "missing file")),
        )
    }

    @Test
    fun onlyTheUnresolvableLocalTargetIsReported() = setup(object {
        init {
            write("README.md", "# Readme")
            write("docs/images/logo.png", "png")
            write("docs/Build.kt", "class Build")
            write(
                "docs/guide.md",
                """
                [Readme](../README.md), [docs folder](images), [from root](/README.md),
                [spaced](my%20notes.md), [site](https://example.com/missing.md), [mail](mailto:a@b.c).

                ![Logo](images/logo.png) [source line](Build.kt#L1) [control](gone.md)
                """,
            )
            write("docs/my notes.md", "notes")
        }
    }) exercise {
        MarkdownLinkChecker(root).brokenLinks(listOf("docs/guide.md"))
    } verify { result ->
        result.assertIsEqualTo(listOf(BrokenLink("docs/guide.md", 4, "gone.md", "missing file")))
    }

    @Test
    fun missingSameFileAnchorIsReported() = setup(object {
        init {
            write(
                "guide.md",
                """
                # Guide

                ## Install

                Jump to [install](#install) or [usage](#usage).
                """,
            )
        }
    }) exercise {
        MarkdownLinkChecker(root).brokenLinks(listOf("guide.md"))
    } verify { result ->
        result.assertIsEqualTo(
            listOf(BrokenLink("guide.md", 5, "#usage", "missing heading")),
        )
    }

    @Test
    fun crossFileAnchorsResolveAgainstGithubHeadingSlugs() = setup(object {
        init {
            write(
                "context/playbook.md",
                """
                # Playbook

                ## Run `check` (Locally!)

                ## Notes

                ## Notes
                """,
            )
            write(
                "guide.md",
                """
                [run](context/playbook.md#run-check-locally), [second notes](context/playbook.md#notes-1),
                [gone](context/playbook.md#publishing), [source line](context/playbook.md#L3)
                """,
            )
        }
    }) exercise {
        MarkdownLinkChecker(root).brokenLinks(listOf("guide.md"))
    } verify { result ->
        result.assertIsEqualTo(
            listOf(
                BrokenLink("guide.md", 2, "context/playbook.md#publishing", "missing heading"),
                BrokenLink("guide.md", 2, "context/playbook.md#L3", "missing heading"),
            ),
        )
    }
}
