@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.adapter.git.captureProcess
import com.zegreatrob.tools.workcards.TestWorkspace
import kotlinx.cinterop.toKString
import platform.posix.getenv

actual val packagedVersion: String get() = checkNotNull(getenv("EXPECTED_VERSION")?.toKString())

actual fun runPackagedCli(workingDirectory: TestWorkspace, vararg arguments: String): CliRun {
    val launcher = checkNotNull(getenv("WORK_CARDS_LAUNCHER")?.toKString())
    val result = captureProcess(listOf(launcher) + arguments, workingDirectory.path, mapOf("PWD" to workingDirectory.path))
    return CliRun(result.status, result.stdout, result.stderr)
}
