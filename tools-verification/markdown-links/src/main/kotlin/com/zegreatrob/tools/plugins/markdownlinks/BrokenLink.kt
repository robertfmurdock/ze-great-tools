package com.zegreatrob.tools.plugins.markdownlinks

data class BrokenLink(
    val source: String,
    val line: Int,
    val target: String,
    val problem: String,
)
