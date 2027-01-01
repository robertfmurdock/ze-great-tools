package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.TestWorkspace
import kotlin.js.json

@JsModule("node:child_process")
@JsNonModule
private external val childProcess: dynamic

actual val packagedVersion: String get() = WORK_CARDS_VERSION

actual fun runPackagedCli(workingDirectory: TestWorkspace, vararg arguments: String): CliRun {
    val launcher = js("process.env.WORK_CARDS_LAUNCHER") as String
    val options = json("cwd" to workingDirectory.path, "encoding" to "utf8")
    val result = childProcess.spawnSync(launcher, arguments, options)
    if (result.error != null) throw result.error
    return CliRun(result.status, result.stdout, result.stderr)
}
