package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.TestWorkspace
import java.io.File

actual val packagedVersion: String get() = WORK_CARDS_VERSION

actual fun runPackagedCli(workingDirectory: TestWorkspace, vararg arguments: String): CliRun {
    val launcher = System.getProperty("workCardsLauncher") ?: error("workCardsLauncher system property is not set")
    val process = ProcessBuilder(listOf(launcher) + arguments)
        .directory(File(workingDirectory.path))
        .start()
    val stdout = process.inputStream.bufferedReader().readText()
    val stderr = process.errorStream.bufferedReader().readText()
    return CliRun(process.waitFor(), stdout, stderr)
}
