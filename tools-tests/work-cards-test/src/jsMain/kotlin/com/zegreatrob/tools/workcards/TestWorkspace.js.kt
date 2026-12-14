package com.zegreatrob.tools.workcards

import kotlin.js.json

@JsModule("node:fs")
@JsNonModule
private external val fs: dynamic

actual fun TestWorkspace.mkdirs() {
    fs.mkdirSync(path, json("recursive" to true))
}

actual fun TestWorkspace.writeText(content: String) {
    TestWorkspace(path.substringBeforeLast('/')).mkdirs()
    fs.writeFileSync(path, content, "utf8")
}

actual fun TestWorkspace.linkTo(target: TestWorkspace) {
    fs.symlinkSync(target.path, path)
}

actual fun TestWorkspace.readText(): String = fs.readFileSync(path, "utf8")
