package com.zegreatrob.tools.workcards.cli

import java.io.File

data class CliRun(val exitCode: Int, val stdout: String, val stderr: String)

fun runPackagedCli(workingDirectory: File, vararg arguments: String): CliRun {
    val launcher = System.getProperty("workCardsLauncher") ?: error("workCardsLauncher system property is not set")
    val process = ProcessBuilder(listOf(launcher) + arguments)
        .directory(workingDirectory)
        .start()
    val stdout = process.inputStream.bufferedReader().readText()
    val stderr = process.errorStream.bufferedReader().readText()
    return CliRun(process.waitFor(), stdout, stderr)
}
