package com.zegreatrob.tools.digger.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.ProcessError
import com.zegreatrob.tools.adapter.git.runProcess
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.getEnvironmentVariable
import com.zegreatrob.tools.test.git.removeDirectory
import kotlin.test.Test

class NpmDistributionTest {
    @Test
    fun offlineInstallRunsTheBuiltVersionAndFindsHelpAndGuideOutsideTheCheckout() = setup(object {
        val archive = getEnvironmentVariable("DIGGER_PACKAGE") ?: error("Missing Digger npm archive")
        val version = getEnvironmentVariable("EXPECTED_VERSION") ?: error("Missing build version")
        val consumer = createTempDirectory()

        fun run(vararg command: String) = try {
            runProcess(command.toList(), consumer)
        } catch (failure: ProcessError) {
            error(failure.toUserMessage())
        }

        fun digger(argument: String) = run("./node_modules/.bin/digger", argument)
    }) exercise {
        run("npm", "install", "--offline", "--cache", "./cache", "--prefix", ".", "--no-save", "--ignore-scripts", "--no-audit", "--no-fund", archive)
        InstalledOutput(digger("--version"), digger("--help"), digger("guide"))
    } verifyAnd { result ->
        result.version.trim().assertIsEqualTo("digger version $version")
        result.help.contains("Digger extracts contribution metadata").assertIsEqualTo(true)
        assertGuideIncludesRequiredPhrases(result.guide)
    } teardown {
        removeDirectory(consumer)
    }

    private data class InstalledOutput(val version: String, val help: String, val guide: String)
}
