package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface WorkCardExampleTestSpec {
    var workspace: File

    fun configure(exampleFile: String?)
    fun example(): ExampleResult

    data class ExampleResult(val text: String = "", val error: String = "")

    @BeforeTest
    fun createWorkspace() {
        workspace = createTempDirectory("work-cards").toFile()
    }

    @AfterTest
    fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    @Test
    fun showsRepositoryExampleWithoutReinterpretingItsStructure() = setup(object {
        val path = "docs/sample ticket.md"
        val content = "---\nsize: S\n---\n# Ticket\n\n[How we work](process.md)"
    }) {
        workspace.resolve(path).apply { parentFile.mkdirs() }.writeText("$content\n")
        configure(path)
    } exercise {
        example()
    } verify { result ->
        result.assertIsEqualTo(ExampleResult(text = content))
    }

    @Test
    fun explainsHowToConfigureAnExample() = setup(object {
        val message = "No work card example configured. Set exampleFile to a workspace-relative path."
    }) {
        configure(null)
    } exercise {
        example()
    } verify { result ->
        result.text.assertIsEqualTo("")
        result.error.contains(message).assertIsEqualTo(true, result.error)
    }

    @Test
    fun namesUnreadableExample() = setup(object {
        val message = "Cannot read work card example: docs/missing.md"
    }) {
        configure("docs/missing.md")
    } exercise {
        example()
    } verify { result ->
        result.text.assertIsEqualTo("")
        result.error.contains(message).assertIsEqualTo(true, result.error)
    }

    @Test
    fun rejectsPathsOutsideWorkspace() = setup(object {
        val message = "Work card example must be relative to and inside the workspace."
    }) {
        configure("../sample.md")
    } exercise {
        example()
    } verify { result ->
        result.text.assertIsEqualTo("")
        result.error.contains(message).assertIsEqualTo(true, result.error)
    }
}
