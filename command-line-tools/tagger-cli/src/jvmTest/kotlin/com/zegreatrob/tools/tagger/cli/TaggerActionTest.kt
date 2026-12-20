package com.zegreatrob.tools.tagger.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.test.git.initializeGitRepo
import org.yaml.snakeyaml.Yaml
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test

class TaggerActionTest512 : TaggerActionTest("5.12.0")

class TaggerActionTest513 : TaggerActionTest("5.13.0")

abstract class TaggerActionTest(private val version: String) {
    private val root = createTempDirectory().toFile()
    private val repo = root.resolve("checkout").apply { mkdir() }
    private val origin = root.resolve("origin").apply { mkdir() }

    @AfterTest
    fun cleanup() {
        root.deleteRecursively()
    }

    @Test
    fun previewShowsHeadWithoutCreatingEitherTag() = setup(object {
        val head = checkout()
    }) exercise {
        tag("tag-dry-run" to "true")
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.1", "snapshot" to "false", "outcome" to "preview"))
        result.log.contains("Would create annotated tag '1.0.1' at $head").assertIsEqualTo(true, result.log)
        repo.git("tag").assertIsEqualTo("1.0.0")
        origin.git("tag").assertIsEqualTo("1.0.0")
    }

    @Test
    fun existingTagOnAnotherCommitSkipsWithoutMovingEitherRef() = setup(object {
        val original = checkoutWithConflict()
    }) exercise {
        tag("version" to "1.0.0")
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.0", "snapshot" to "false", "outcome" to "skipped"))
        result.log.contains("Tag 1.0.0 already exists on a different commit").assertIsEqualTo(true, result.log)
        repo.git("rev-parse", "1.0.0").assertIsEqualTo(original)
        origin.git("rev-parse", "1.0.0").assertIsEqualTo(original)
    }

    private fun checkoutWithConflict(): String {
        checkout()
        return repo.git("rev-parse", "1.0.0")
    }

    @Test
    fun calculationLogsWarningsAndReasonsForForcedSnapshotWithoutUpstream() = setup(object {
        init {
            checkout()
            repo.git("branch", "--unset-upstream")
        }
    }) exercise {
        action("allow-detached-head" to "true", "force-snapshot" to "true")
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.1-SNAPSHOT", "snapshot" to "true", "outcome" to "calculated"))
        result.log.contains("FORCED").assertIsEqualTo(true, result.log)
        result.log.contains("Without upstream tracking").assertIsEqualTo(true, result.log)
    }

    @Test
    fun strictConflictFailsWithTagDiagnostic() = setup(object {
        val original = checkoutWithConflict()
    }) exercise {
        tag("version" to "1.0.0", "warnings-as-errors" to "true")
    } verify { result ->
        result.exit.assertIsEqualTo(1, result.log)
        result.log.contains("Tag 1.0.0 already exists on a different commit").assertIsEqualTo(true, result.log)
        result.outputs.assertIsEqualTo(emptyMap())
        repo.git("rev-parse", "1.0.0").assertIsEqualTo(original)
        origin.git("rev-parse", "1.0.0").assertIsEqualTo(original)
    }

    @Test
    fun strictCalculationFailsWithUpstreamDiagnostic() = setup(object {
        init {
            checkout()
            repo.git("branch", "--unset-upstream")
        }
    }) exercise {
        action("allow-detached-head" to "true", "warnings-as-errors" to "true")
    } verify { result ->
        result.exit.assertIsEqualTo(1, result.log)
        result.log.contains("WARNINGS_AS_ERRORS").assertIsEqualTo(true, result.log)
        result.log.contains("Without upstream tracking").assertIsEqualTo(true, result.log)
        result.outputs.assertIsEqualTo(emptyMap())
    }

    @Test
    fun detachedOptInAllowsTagAtHead() = setup(object {
        val head = checkout()
        init {
            repo.git("checkout", "--detach")
        }
    }) exercise {
        tag("allow-detached-head" to "true")
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.1", "snapshot" to "false", "outcome" to "success"))
        origin.git("rev-parse", "1.0.1^{}").assertIsEqualTo(head)
    }

    @Test
    fun ordinaryTagReachesOrigin() = setup(object {
        val head = checkout()
    }) exercise {
        tag()
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.1", "snapshot" to "false", "outcome" to "success"))
        origin.git("rev-parse", "1.0.1^{}").assertIsEqualTo(head)
    }

    @Test
    fun defaultOverridesFileForceSnapshot() = stableDespiteFile()

    @Test
    fun explicitFalseOverridesFileForceSnapshot() = stableDespiteFile("force-snapshot" to "false")

    private fun stableDespiteFile(vararg inputs: Pair<String, String>) = setup(object {
        init {
            checkout(forceSnapshot = true)
        }
    }) exercise {
        action(*inputs)
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.1", "snapshot" to "false", "outcome" to "calculated"))
    }

    private fun checkout(forceSnapshot: Boolean = false): String {
        origin.git("init", "--bare")
        repo.resolve(".tagger").writeText("""{"releaseBranch":"master","forceSnapshot":$forceSnapshot}""")
        initializeGitRepo(repo.path, origin.path, setOf(".tagger"), listOf("base", "[patch] change"), "1.0.0")
        repo.git("push", "--tags", "origin")
        return repo.git("rev-parse", "HEAD")
    }

    private fun File.git(vararg arguments: String): String {
        val process = ProcessBuilder("git", *arguments).directory(this).redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { log }
        return log.trim()
    }

    private fun tag(vararg inputs: Pair<String, String>) = action(
        "command" to "tag",
        "version" to "1.0.1",
        "user-name" to "Tagger Test",
        "user-email" to "tagger@example.org",
        *inputs,
    )

    private data class Result(val exit: Int, val log: String, val outputs: Map<String, String>)

    private fun action(vararg inputs: Pair<String, String>): Result {
        val metadata = Yaml().load<Map<String, Any>>(File("../../action.yml").readText())
        val defaults = (metadata["inputs"] as Map<*, *>).entries.associate { (name, spec) ->
            name.toString() to ((spec as Map<*, *>)["default"]?.toString() ?: "")
        }
        val values = defaults + ("tagger-version" to version) + inputs
        val steps = (metadata["runs"] as Map<*, *>)["steps"] as List<*>
        val step = steps.filterIsInstance<Map<*, *>>().single { it["id"] == "tagger" }
        val output = root.resolve("output").apply { createNewFile() }
        val builder = ProcessBuilder("bash", "-e", "-c", step["run"].toString()).directory(repo)
        builder.environment().apply {
            keys.retainAll(setOf("HOME", "PATH", "TMPDIR", "npm_config_cache", "GIT_CONFIG_GLOBAL", "GIT_CONFIG_SYSTEM"))
            put("GITHUB_OUTPUT", output.path)
            (step["env"] as Map<*, *>).forEach { (name, expression) ->
                put(name.toString(), values.getValue(expression.toString().removePrefix("\${{ inputs.").removeSuffix(" }}")))
            }
        }
        val process = builder.redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        val exit = process.waitFor()
        val written = output.readLines().associate { it.substringBefore("=") to it.substringAfter("=") }
        val outputs = (metadata["outputs"] as Map<*, *>).entries.mapNotNull { (name, spec) ->
            val expression = (spec as Map<*, *>)["value"].toString()
            val key = expression.removePrefix("\${{ steps.tagger.outputs.").removeSuffix(" }}")
            written[key]?.let { name.toString() to it }
        }.toMap()
        return Result(exit, log, outputs)
    }
}
