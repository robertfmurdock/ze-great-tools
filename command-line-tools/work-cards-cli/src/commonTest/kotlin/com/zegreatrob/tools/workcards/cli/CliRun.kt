package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.tools.workcards.TestWorkspace

data class CliRun(val exitCode: Int, val stdout: String, val stderr: String)

expect val packagedVersion: String

expect fun runPackagedCli(workingDirectory: TestWorkspace, vararg arguments: String): CliRun

fun CliRun.successfulReport(): String {
    exitCode.assertIsEqualTo(0, stderr)
    return stdout.trimEnd()
}

fun CliRun.listing() = com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Listing(
    successfulReport(),
    stderr.lines().filter { it.startsWith("WARNING: ") }.map { it.removePrefix("WARNING: ") },
)
