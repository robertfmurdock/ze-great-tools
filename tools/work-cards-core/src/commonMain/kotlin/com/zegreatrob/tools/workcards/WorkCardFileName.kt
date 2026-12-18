@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

internal class WorkCardFileName(val prefix: String, val digits: String) {
    val id get() = "$prefix-$digits"
}

private val cardFilePattern = Regex("([A-Za-z]+)-([0-9]+)-.*\\.md")

internal fun WorkspaceFile.cardFileName(): WorkCardFileName? {
    if (!isFile) return null
    return parseCardName(name)
}

internal fun parseCardName(name: String): WorkCardFileName? {
    val (prefix, digits) = cardFilePattern.matchEntire(name)?.destructured ?: return null
    return WorkCardFileName(prefix, digits)
}
