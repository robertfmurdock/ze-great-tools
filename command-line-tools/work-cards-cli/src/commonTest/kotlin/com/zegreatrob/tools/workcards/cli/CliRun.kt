package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.TestWorkspace

data class CliRun(val exitCode: Int, val stdout: String, val stderr: String)

expect fun runPackagedCli(workingDirectory: TestWorkspace, vararg arguments: String): CliRun
