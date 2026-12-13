package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.workcards.ExplainWorkCardTestSpec.WorkCardSettings
import kotlin.io.path.createTempDirectory
import kotlin.test.Test

class WorkCardsPluginFunctionalTest {
    @Test
    fun missingPrefixExplainsHowToRequestAnId() = setup(object {
        val workspace = workspaceWithCard()
    }) exercise {
        workCardsRunner(workspace, "nextWorkCardId", "-q").buildAndFail()
    } verifyAnd { result ->
        result.output.contains("Supply a work card prefix, for example --prefix=TOOL.").assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun referencesTaskReusesConfigurationCache() = setup(object {
        val workspace = workspaceWithCard()
        fun references() = workCardsRunner(workspace, "findWorkCardReferences", "--card=TOOL-1", "--configuration-cache").build()
    }) {
        references()
    } exercise {
        references()
    } verifyAnd { result ->
        result.output.contains("Configuration cache entry reused.").assertIsEqualTo(true, result.output)
        result.output.contains("Incoming references to TOOL-1").assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }

    private fun workspaceWithCard() = createTempDirectory("work-cards-plugin").toFile().apply {
        resolve("settings.gradle.kts").writeText("")
        resolve("build.gradle.kts").writeText(workCardsBuildScript(WorkCardSettings()))
        resolve("agents.d/work").mkdirs()
        resolve("agents.d/work/TOOL-1-card.md").writeText("# TOOL-1")
    }

    @Test
    fun missingCardOptionExplainsHowToSupplyOne() = setup(object {
        val workspace = workspaceWithCard()
    }) exercise {
        workCardsRunner(workspace, "explainWorkCard", "-q").buildAndFail()
    } verifyAnd { result ->
        result.output
            .contains("Supply a work card ID, for example --card=TOOL-65.")
            .assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun secondRunReusesConfigurationCacheAndPrintsSameReport() = setup(object {
        val workspace = workspaceWithCard()
        fun explain() = workCardsRunner(workspace, "explainWorkCard", "--card=TOOL-1", "--configuration-cache").build()
    }) {
        explain()
    } exercise {
        explain()
    } verifyAnd { result ->
        result.output
            .contains("Configuration cache entry reused.")
            .assertIsEqualTo(true, result.output)
        result.output
            .contains("TOOL-1 (active) — agents.d/work/TOOL-1-card.md\n1 | # TOOL-1\n")
            .assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun explainingCardSchedulesNoOtherTasks() = setup(object {
        val workspace = workspaceWithCard().apply {
            resolve("build.gradle.kts").appendText("\napply(plugin = \"java\")\n")
        }
    }) exercise {
        workCardsRunner(workspace, "explainWorkCard", "--card=TOOL-1").build()
    } verifyAnd { result ->
        result.tasks
            .map { it.path }
            .assertIsEqualTo(listOf(":explainWorkCard"))
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun projectPropertyDoesNotSupplyCardId() = setup(object {
        val workspace = workspaceWithCard()
    }) exercise {
        workCardsRunner(workspace, "explainWorkCard", "-Pcard=TOOL-1", "-q").buildAndFail()
    } verifyAnd { result ->
        result.output.contains("Supply a work card ID, for example --card=TOOL-65.")
            .assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun explainTaskHelpDocumentsCardOption() = setup(object {
        val workspace = workspaceWithCard()
    }) exercise {
        workCardsRunner(workspace, "help", "--task", "explainWorkCard").build()
    } verifyAnd { result ->
        result.output.contains("--card").assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun listingTaskHelpDocumentsStatusValues() = setup(object {
        val workspace = workspaceWithCard()
    }) exercise {
        workCardsRunner(workspace, "help", "--task", "listWorkCards").build()
    } verifyAnd { result ->
        result.output.contains("--card-status").assertIsEqualTo(true, result.output)
        result.output.contains("active, archived, or all").assertIsEqualTo(true, result.output)
        listOf("ACTIVE", "ARCHIVED", "ALL").forEach { value ->
            result.output.contains(value).assertIsEqualTo(true, result.output)
        }
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun listingTaskWithFieldReusesConfigurationCacheAndRunsAloneWithJavaApplied() = setup(object {
        val workspace = workspaceWithCard().apply {
            resolve("build.gradle.kts").appendText(
                "\napply(plugin = \"java\")\n" +
                    "workCards { field(\"estimate\") { section.set(\"Time\"); pattern.set(\"x\"); missing.set(\"No estimate\") } }\n",
            )
        }
        fun list() = workCardsRunner(workspace, "listWorkCards", "--configuration-cache").build()
    }) {
        list()
    } exercise {
        list()
    } verifyAnd { result ->
        result.output.contains("Configuration cache entry reused.").assertIsEqualTo(true, result.output)
        result.tasks.map { it.path }.assertIsEqualTo(listOf(":listWorkCards"))
        result.output.contains("- TOOL-1 · No estimate · ").assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }

    @Test
    fun fieldWithBothFrontmatterKeyAndSectionFailsNamingTheField() = setup(object {
        val workspace = workspaceWithCard().apply {
            resolve("build.gradle.kts").appendText(
                "\nworkCards { field(\"estimate\") { frontmatterKey.set(\"estimate\"); " +
                    "section.set(\"Time\"); pattern.set(\"x\"); missing.set(\"none\") } }\n",
            )
        }
    }) exercise {
        workCardsRunner(workspace, "listWorkCards", "-q").buildAndFail()
    } verifyAnd { result ->
        result.output
            .contains("Work card field 'estimate' needs either frontmatterKey, or both section and pattern.")
            .assertIsEqualTo(true, result.output)
    } teardown {
        workspace.deleteRecursively()
    }
}
