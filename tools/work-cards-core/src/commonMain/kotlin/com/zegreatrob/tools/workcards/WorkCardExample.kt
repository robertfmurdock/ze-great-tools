@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
fun workCardExample(workspace: WorkspaceFile, exampleFile: String?): String {
    require(!exampleFile.isNullOrBlank()) {
        "No work card example configured. Set exampleFile to a workspace-relative path."
    }
    val readError = "Cannot read work card example: $exampleFile"
    return try {
        val file = workspace.exampleWithinWorkspace(exampleFile)
        require(file.isFile) { readError }
        file.readText().removeSuffix("\n").removeSuffix("\r")
    } catch (failure: WorkspaceFailure) {
        throw IllegalArgumentException(readError, failure)
    }
}

private fun WorkspaceFile.exampleWithinWorkspace(path: String): WorkspaceFile {
    // Collapsing a missing directory followed by ".." can expose an unresolved symlink.
    val file = resolve(path).canonicalFile.canonicalFile
    require(!WorkspaceFile(path).isAbsolute && file.startsWith(canonicalFile)) {
        "Work card example must be relative to and inside the workspace."
    }
    return file
}
