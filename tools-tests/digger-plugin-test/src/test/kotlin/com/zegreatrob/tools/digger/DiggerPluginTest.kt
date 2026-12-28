package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.minassert.assertIsNotEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test

class DiggerPluginTest {
    @Test
    fun `report descriptions point to both files under the configured build directory`() = setup(object {
        val project = ProjectBuilder.builder().build()
        val reports = project.layout.projectDirectory.dir("reports")
    }) exercise {
        project.plugins.apply("com.zegreatrob.tools.digger")
        project.layout.buildDirectory.set(reports)
    } verify {
        val current = project.tasks.getByName("currentContributionData") as CurrentContributionData
        val all = project.tasks.getByName("allContributionData") as AllContributionData
        val currentPath = current.outputFile.get().asFile.relativeTo(reports.asFile).invariantSeparatorsPath
        val allPath = all.outputFile.get().asFile.relativeTo(reports.asFile).invariantSeparatorsPath
        current.description.orEmpty().contains(currentPath).assertIsEqualTo(true, "Missing $currentPath in current report help")
        all.description.orEmpty().contains(allPath).assertIsEqualTo(true, "Missing $allPath in history report help")
    }

    @Test
    fun `plugin registers diggerGuide task`() = setup(object {
        val project = ProjectBuilder.builder().build()
    }) exercise {
        project.plugins.apply("com.zegreatrob.tools.digger")
    } verify {
        project.tasks.findByName("diggerGuide")
            .assertIsNotEqualTo(null, "Expected diggerGuide task to be registered")
    }

    @Test
    fun `diggerGuide task loads content from markdown resource`() = setup(object {
        val project = ProjectBuilder.builder().build()
    }) exercise {
        project.plugins.apply("com.zegreatrob.tools.digger")
        val task = project.tasks.findByName("diggerGuide") as DiggerGuideTask
        task.getGuideContent()
    } verify { content ->
        content.contains("Use Digger when:")
            .assertIsEqualTo(true, "Expected guide content to contain CLI guide text")
    }

    @Test
    fun `extension showCommands defaults to false`() = setup(object {
        val project = ProjectBuilder.builder().build()
    }) exercise {
        project.plugins.apply("com.zegreatrob.tools.digger")
        project.extensions.getByType(DiggerExtension::class.java)
    } verify { extension ->
        extension.showCommands
            .get()
            .assertIsEqualTo(false, "Expected showCommands default value to be false")
    }

    @Test
    fun `extension showCommands can be set to true`() = setup(object {
        val project = ProjectBuilder.builder().build()
    }) exercise {
        project.plugins.apply("com.zegreatrob.tools.digger")
        val extension = project.extensions.getByType(DiggerExtension::class.java)
        extension.showCommands.set(true)
        extension
    } verify { extension ->
        extension.showCommands
            .get()
            .assertIsEqualTo(true, "Expected showCommands to be settable")
    }
}
