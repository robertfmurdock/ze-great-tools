package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

interface InstallWorkCardsSkillTestSpec : WorkCardsSkillTestSpec {
    data class Installation(val success: Boolean, val message: String)

    fun install(workspace: TestWorkspace, target: String? = null, force: Boolean = false): Installation

    @Test
    fun installsProjectSkill() = installs(null, ".agents/skills/work-cards/SKILL.md")

    @Test
    fun installsClaudeSkill() = installs("claude", ".claude/skills/work-cards/SKILL.md")

    @Test
    fun installsInCustomDirectory() = installs("team skills/work-cards", "team skills/work-cards/SKILL.md")

    @Test
    fun preservesLocalChangesWithoutForce() = setup(object {
        val workspace = TestWorkspace()
        val file = workspace.resolve(".agents/skills/work-cards/SKILL.md")
    }) {
        file.writeText("team guidance")
    } exercise {
        install(workspace)
    } verifyAnd { result ->
        result.success.assertIsEqualTo(false)
        result.message.contains(".agents/skills/work-cards/SKILL.md differs").assertIsEqualTo(true, result.message)
        result.message.contains("--force").assertIsEqualTo(true, result.message)
        file.readText().assertIsEqualTo("team guidance")
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun leavesMatchingSkillAlone() = setup(object {
        val workspace = TestWorkspace()
        val path = ".agents/skills/work-cards/SKILL.md"
        val expected = exportSkill(workspace)
    }) {
        workspace.resolve(path).writeText(expected)
    } exercise {
        install(workspace)
    } verifyAnd { result ->
        result.assertIsEqualTo(Installation(true, "Unchanged $path"))
        workspace.resolve(path).readText().assertIsEqualTo(expected)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun forceReplacesDifferingSkill() = setup(object {
        val workspace = TestWorkspace()
        val path = ".claude/skills/work-cards/SKILL.md"
        val expected = exportSkill(workspace)
    }) {
        workspace.resolve(path).writeText("old guidance")
    } exercise {
        install(workspace, "claude", force = true)
    } verifyAnd { result ->
        result.assertIsEqualTo(Installation(true, "Updated $path"))
        workspace.resolve(path).readText().assertIsEqualTo(expected)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun reportsBlockedDirectoryWithoutDamagingIt() = setup(object {
        val workspace = TestWorkspace()
        val blocker = workspace.resolve("blocked")
    }) {
        blocker.writeText("keep")
    } exercise {
        install(workspace, "blocked/work-cards", force = true)
    } verifyAnd { result ->
        result.success.assertIsEqualTo(false)
        result.message.contains("Cannot install blocked/work-cards/SKILL.md").assertIsEqualTo(true, result.message)
        blocker.readText().assertIsEqualTo("keep")
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun forceCannotReplaceSkillThroughLinkedDirectory() = setup(object {
        val root = TestWorkspace()
        val workspace = root.resolve("project")
        val outside = root.resolve("other")
        val skill = outside.resolve("SKILL.md")
    }) {
        workspace.mkdirs()
        skill.writeText("other project")
        workspace.resolve("linked").linkTo(outside)
    } exercise {
        install(workspace, "linked", force = true)
    } verifyAnd { result ->
        result.success.assertIsEqualTo(false)
        result.message.contains("symbolic link").assertIsEqualTo(true, result.message)
        skill.readText().assertIsEqualTo("other project")
    } teardown {
        root.deleteRecursively()
    }

    private fun installs(target: String?, path: String) = setup(object {
        val workspace = TestWorkspace()
        val expected = exportSkill(workspace)
    }) exercise {
        install(workspace, target)
    } verifyAnd { result ->
        result.assertIsEqualTo(Installation(true, "Installed $path"))
        workspace.resolve(path).readText().assertIsEqualTo(expected)
    } teardown {
        workspace.deleteRecursively()
    }
}
