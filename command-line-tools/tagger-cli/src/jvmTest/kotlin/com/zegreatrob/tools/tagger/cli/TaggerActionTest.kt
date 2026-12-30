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

class LocalTaggerActionTest : TaggerActionTest("file:${System.getProperty("taggerPackage")}") {
    override val explicitTagSettings = arrayOf("push-scope" to "all", "fail-on-tag-conflict" to "false", "provenance" to "disabled")
    override val independentVersionSettings = arrayOf("provenance" to "disabled")

    @Test
    fun conflictOptInFailsWithoutPublishingOutputsForADifferentTagOnHead() = setup(object {}) {
        checkout()
        repo.git("tag", "1.0.3")
    } exercise {
        tag("version" to "1.0.9", "provenance" to "disabled", "push-scope" to "requested", "fail-on-tag-conflict" to "true")
    } verify { result ->
        result.exit.assertIsEqualTo(1, result.log)
        result.outputs.assertIsEqualTo(emptyMap())
        result.log.contains("1.0.3").assertIsEqualTo(true, result.log)
        result.log.contains("1.0.9").assertIsEqualTo(true, result.log)
    }

    @Test
    fun conflictOptInFromSettingsReportsWrongBranchAsSkipped() = setup(object {}) {
        checkout()
        repo.resolve(".tagger").writeText("""{"releaseBranch":"main","failOnTagConflict":true}""")
    } exercise {
        tag("provenance" to "disabled", "push-scope" to "requested")
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.1", "snapshot" to "false", "outcome" to "skipped"))
        result.log.contains("not on release branch main").assertIsEqualTo(true, result.log)
        result.log.contains("\"reason\"").assertIsEqualTo(true, result.log)
    }

    @Test
    fun explicitFalseOverridesConflictOptInFromSettings() = setup(object {}) {
        checkout()
        repo.git("tag", "1.0.3")
        repo.resolve(".tagger").writeText("""{"releaseBranch":"master","failOnTagConflict":true}""")
    } exercise {
        tag("version" to "1.0.9", "provenance" to "disabled", "push-scope" to "requested", "fail-on-tag-conflict" to "false")
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.9", "snapshot" to "false", "outcome" to "skipped"))
        result.log.contains("1.0.3").assertIsEqualTo(true, result.log)
    }

    @Test
    fun omittedScopeReportsUpcomingDefaultWhileStillPushingAllTags() = setup(object {
        init {
            checkout()
            repo.git("tag", "private-note", "HEAD~1")
        }
    }) exercise {
        tag()
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs["outcome"].assertIsEqualTo("success", result.log)
        result.log.contains("WARNING: Push scope is omitted").assertIsEqualTo(true, result.log)
        result.log.contains("WARNING: The provenance default was used").assertIsEqualTo(true, result.log)
        result.log.contains("WARNING: The failOnTagConflict default was used").assertIsEqualTo(true, result.log)
        origin.git("tag").assertIsEqualTo("1.0.0\n1.0.1\nprivate-note")
    }

    @Test
    fun omittedScopeInheritsRequestedFromSettings() = expectOnlyNewTag(setting = "requested")

    @Test
    fun requestedInputOverridesAllTagsSetting() = expectOnlyNewTag("all", "push-scope" to "requested")

    private fun expectOnlyNewTag(setting: String, vararg inputs: Pair<String, String>) = setup(object {
        val head = checkout()
    }) {
        repo.resolve(".tagger").writeText("""{"releaseBranch":"master","pushScope":"$setting"}""")
        repo.git("tag", "private-note", "HEAD~1")
    } exercise {
        tag("provenance" to "disabled", *inputs)
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        origin.git("tag").assertIsEqualTo("1.0.0\n1.0.1")
        origin.git("rev-parse", "1.0.1^{}").assertIsEqualTo(head)
    }

    @Test
    fun freshCheckoutRejectsMissingIncompleteAndWrongVersionRecordsBeforeTagging() = setup(object {
        val head = checkout()
        val record = root.resolve("restored")
        val inputs = arrayOf("provenance" to "required", "provenance-file" to record.path)
    }) exercise {
        val missing = tag(*inputs)
        record.writeText("version=1.0.1\ncommit=")
        val incomplete = tag(*inputs)
        record.writeText("version=1.0.2\ncommit=$head\n")
        Triple(missing, incomplete, tag(*inputs))
    } verify { (missing, incomplete, mismatch) ->
        listOf(missing, incomplete, mismatch).forEach {
            it.exit.assertIsEqualTo(1, it.log)
            it.outputs.assertIsEqualTo(emptyMap())
            it.log.contains(record.path).assertIsEqualTo(true, it.log)
        }
        missing.log.contains("same build").assertIsEqualTo(true, missing.log)
        incomplete.log.contains("Invalid calculation record").assertIsEqualTo(true, incomplete.log)
        mismatch.log.contains("Expected 1.0.2 at $head").assertIsEqualTo(true, mismatch.log)
        mismatch.log.contains("got 1.0.1 at $head").assertIsEqualTo(true, mismatch.log)
        repo.git("tag").assertIsEqualTo("1.0.0")
        origin.git("tag").assertIsEqualTo("1.0.0")
    }

    @Test
    fun disabledOverrideIgnoresStaleSettingsRecordForExternalVersion() = setup(object {
        val head = checkout()
        val record = root.resolve("stale")
    }) {
        repo.resolve(".tagger").writeText("""{"releaseBranch":"master","provenance":"required","provenanceFile":"${record.path}"}""")
        record.writeText("version=1.0.1\ncommit=$head\n")
    } exercise {
        tag("version" to "2.0.0", "provenance" to "disabled")
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        origin.git("rev-parse", "2.0.0^{}").assertIsEqualTo(head)
    }

    @Test
    fun requiredCalculationSurvivesForcedSnapshotAndTransfersToAnotherCheckout() = setup(object {
        val head = checkout()
        val mode = "provenance" to "required"
        val restored = root.resolve("restored record")
    }) exercise {
        val calculation = action(mode)
        val smoke = action(mode, "force-snapshot" to "true")
        val record = File(checkNotNull(calculation.outputs["provenance-file"]) { calculation.log })
        record.copyTo(restored)
        repo.renameTo(root.resolve("first"))
        root.git("clone", "-b", "master", origin.path, repo.path)
        Triple(calculation, smoke, tag(mode, "provenance-file" to restored.path))
    } verify { (calculation, smoke, tagged) ->
        calculation.outputs["version"].assertIsEqualTo("1.0.1")
        smoke.outputs["snapshot"].assertIsEqualTo("true", smoke.log)
        smoke.outputs["provenance-file"].assertIsEqualTo(null)
        tagged.exit.assertIsEqualTo(0, tagged.log)
        repo.git("rev-parse", "1.0.1^{}").assertIsEqualTo(head)
        origin.git("rev-parse", "1.0.1^{}").assertIsEqualTo(head)
    }
}

abstract class TaggerActionTest(private val version: String) {
    protected val root = createTempDirectory().toFile()
    protected val repo = root.resolve("checkout").apply { mkdir() }
    protected val origin = root.resolve("origin").apply { mkdir() }

    // Older CLI versions do not recognize the new inputs.
    protected open val explicitTagSettings = emptyArray<Pair<String, String>>()
    protected open val independentVersionSettings = emptyArray<Pair<String, String>>()

    @AfterTest
    fun cleanup() {
        root.deleteRecursively()
    }

    @Test
    fun previewShowsHeadWithoutCreatingEitherTag() = setup(object {
        val head = checkout()
    }) exercise {
        tag("tag-dry-run" to "true", *independentVersionSettings)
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
        tag("version" to "1.0.0", *explicitTagSettings)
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
        tag("version" to "1.0.0", "warnings-as-errors" to "true", *explicitTagSettings)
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
        action("allow-detached-head" to "true", "warnings-as-errors" to "true", *independentVersionSettings)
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
        tag("allow-detached-head" to "true", *independentVersionSettings)
    } verify { result ->
        result.exit.assertIsEqualTo(0, result.log)
        result.outputs.assertIsEqualTo(mapOf("version" to "1.0.1", "snapshot" to "false", "outcome" to "success"))
        origin.git("rev-parse", "1.0.1^{}").assertIsEqualTo(head)
    }

    @Test
    fun ordinaryTagReachesOrigin() = setup(object {
        val head = checkout()
    }) exercise {
        tag(*independentVersionSettings)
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

    protected fun checkout(forceSnapshot: Boolean = false): String {
        origin.git("init", "--bare")
        repo.resolve(".tagger").writeText("""{"releaseBranch":"master","forceSnapshot":$forceSnapshot}""")
        initializeGitRepo(repo.path, origin.path, setOf(".tagger"), listOf("base", "[patch] change"), "1.0.0")
        repo.git("push", "--tags", "origin")
        return repo.git("rev-parse", "HEAD")
    }

    protected fun File.git(vararg arguments: String): String {
        val process = ProcessBuilder("git", *arguments).directory(this).redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { log }
        return log.trim()
    }

    protected fun tag(vararg inputs: Pair<String, String>) = action(
        "command" to "tag",
        "version" to "1.0.1",
        "user-name" to "Tagger Test",
        "user-email" to "tagger@example.org",
        *inputs,
    )

    protected data class Result(val exit: Int, val log: String, val outputs: Map<String, String>)

    protected fun action(vararg inputs: Pair<String, String>): Result {
        val metadata = Yaml().load<Map<String, Any>>(File("../../action.yml").readText())
        val defaults = (metadata["inputs"] as Map<*, *>).entries.associate { (name, spec) ->
            name.toString() to ((spec as Map<*, *>)["default"]?.toString() ?: "")
        }
        val values = defaults + ("tagger-version" to version) + inputs
        val steps = (metadata["runs"] as Map<*, *>)["steps"] as List<*>
        val step = steps.filterIsInstance<Map<*, *>>().single { it["id"] == "tagger" }
        val output = root.resolve("output").apply { writeText("") }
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
