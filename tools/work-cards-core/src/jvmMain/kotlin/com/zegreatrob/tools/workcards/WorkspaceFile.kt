package com.zegreatrob.tools.workcards

import java.nio.file.Files

typealias WorkspaceFile = java.io.File
internal typealias ReadFailure = java.io.IOException

internal fun WorkspaceFile.isSymbolicLink() = Files.isSymbolicLink(toPath())
