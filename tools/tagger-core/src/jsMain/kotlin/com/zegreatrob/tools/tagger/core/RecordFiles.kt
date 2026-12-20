package com.zegreatrob.tools.tagger.core

@JsModule("node:fs")
@JsNonModule
private external object RecordFiles {
    fun writeFileSync(path: String, content: String, options: dynamic)
    fun readFileSync(path: String, encoding: String): String
}

internal actual fun readRecord(path: String): String? = try {
    RecordFiles.readFileSync(path, "utf8")
} catch (error: Throwable) {
    if (error.asDynamic().code == "ENOENT") null else throw error
}

internal actual fun createRecord(path: String, content: String) {
    try {
        RecordFiles.writeFileSync(path, content, js("({flag: 'wx'})"))
    } catch (error: Throwable) {
        if (error.asDynamic().code != "EEXIST") throw error
    }
}
