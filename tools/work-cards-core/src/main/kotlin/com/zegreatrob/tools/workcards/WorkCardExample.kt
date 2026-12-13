package com.zegreatrob.tools.workcards

import java.io.File
import java.io.IOException

fun workCardExample(workspace: File, exampleFile: String?): String {
    require(!exampleFile.isNullOrBlank()) {
        "No work card example configured. Set exampleFile to a workspace-relative path."
    }
    val readError = "Cannot read work card example: $exampleFile"
    return try {
        val file = workspace.exampleWithinWorkspace(exampleFile)
        require(file.isFile) { readError }
        file.readText().removeSuffix("\n").removeSuffix("\r")
    } catch (failure: IOException) {
        throw IllegalArgumentException(readError, failure)
    }
}

private fun File.exampleWithinWorkspace(path: String): File {
    val file = resolve(path).canonicalFile
    require(!File(path).isAbsolute && file.startsWith(canonicalFile)) {
        "Work card example must be relative to and inside the workspace."
    }
    return file
}
